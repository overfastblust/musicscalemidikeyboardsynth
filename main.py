import mido
from pynput import keyboard

import config
import mapper
import scale


class Engine:
    def __init__(self):
        self.root_note = config.DEFAULT_ROOT_NOTE
        self.octave_shift = config.DEFAULT_OCTAVE_SHIFT
        self.scale_index = 0
        self.velocity = config.DEFAULT_VELOCITY
        self.chord_mode = False

    @property
    def current_scale(self):
        scale_name = scale.SCALE_NAMES[self.scale_index]
        return scale_name, scale.SCALES[scale_name]

    def clamp_velocity(self):
        self.velocity = max(config.MIN_VELOCITY, min(config.MAX_VELOCITY, self.velocity))


def normalize_key(key):
    if isinstance(key, keyboard.KeyCode):
        return key.char
    return str(key)


def print_velocity(engine):
    print(f"Velocity: {engine.velocity}")


def print_root(engine):
    print(f"Root note: {engine.root_note}")


def print_scale(engine):
    scale_name, _ = engine.current_scale
    print(f"Scale: {scale_name}")


def print_octave(engine):
    print(f"Octave shift: {engine.octave_shift}")


def print_chord_mode(engine):
    state = "ON" if engine.chord_mode else "OFF"
    print(f"Chord mode: {state}")


def note_on(port, notes, velocity):
    if isinstance(notes, int):
        notes = [notes]
    for note in notes:
        port.send(mido.Message("note_on", note=note, velocity=velocity))


def note_off(port, notes):
    if isinstance(notes, int):
        notes = [notes]
    for note in notes:
        port.send(mido.Message("note_off", note=note, velocity=0))


def build_chord(degree, engine):
    _, current_scale = engine.current_scale
    degrees = [degree, degree + 2, degree + 4]
    notes = [
        scale.degree_to_midi(d, engine.root_note, current_scale, engine.octave_shift)
        for d in degrees
    ]
    return sorted(set(notes))


def main():
    engine = Engine()
    active_keys = {}
    scale_hotkeys = {str(i): i - 1 for i in range(1, 10)}
    scale_hotkeys["0"] = 9

    with mido.open_output(config.MIDI_PORT_NAME, virtual=True) as port:
        print_scale(engine)
        print_velocity(engine)
        print_root(engine)
        print_octave(engine)
        print_chord_mode(engine)

        def on_press(key):
            key_id = normalize_key(key)
            if key_id is None:
                return

            if key_id in active_keys:
                return

            if key_id == "Key.esc":
                return False

            if key_id == "Key.ctrl_l":
                engine.velocity -= config.VELOCITY_STEP
                engine.clamp_velocity()
                print_velocity(engine)
                return

            if key_id == "Key.ctrl_r":
                engine.velocity += config.VELOCITY_STEP
                engine.clamp_velocity()
                print_velocity(engine)
                return

            if key_id == "Key.left":
                engine.root_note -= 1
                print_root(engine)
                return

            if key_id == "Key.right":
                engine.root_note += 1
                print_root(engine)
                return

            if key_id == "Key.tab":
                engine.chord_mode = not engine.chord_mode
                print_chord_mode(engine)
                return

            if key_id == "-":
                engine.octave_shift -= 1
                print_octave(engine)
                return

            if key_id == "=":
                engine.octave_shift += 1
                print_octave(engine)
                return

            if key_id in scale_hotkeys:
                index = scale_hotkeys[key_id]
                if index < len(scale.SCALE_NAMES):
                    engine.scale_index = index
                    print_scale(engine)
                return

            if key_id in mapper.KEY_TO_DEGREE:
                degree = mapper.KEY_TO_DEGREE[key_id]
                if engine.chord_mode:
                    notes = build_chord(degree, engine)
                else:
                    scale_name, current_scale = engine.current_scale
                    notes = scale.degree_to_midi(
                        degree, engine.root_note, current_scale, engine.octave_shift
                    )
                note_on(port, notes, engine.velocity)
                active_keys[key_id] = notes

        def on_release(key):
            key_id = normalize_key(key)
            if key_id is None:
                return

            if key_id not in active_keys:
                return

            notes = active_keys.pop(key_id)
            note_off(port, notes)

        with keyboard.Listener(on_press=on_press, on_release=on_release) as listener:
            listener.join()


if __name__ == "__main__":
    main()
