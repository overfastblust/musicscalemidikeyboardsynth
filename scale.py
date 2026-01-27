SCALES = {
    "Major": [0, 2, 4, 5, 7, 9, 11],
    "Minor": [0, 2, 3, 5, 7, 8, 10],
    "Dorian": [0, 2, 3, 5, 7, 9, 10],
    "Mixolydian": [0, 2, 4, 5, 7, 9, 10],
    "Lydian": [0, 2, 4, 6, 7, 9, 11],
    "Phrygian": [0, 1, 3, 5, 7, 8, 10],
    "Locrian": [0, 1, 3, 5, 6, 8, 10],
    "Harmonic Minor": [0, 2, 3, 5, 7, 8, 11],
    "Melodic Minor": [0, 2, 3, 5, 7, 9, 11],
    "Pentatonic": [0, 2, 4, 7, 9],
}

SCALE_NAMES = list(SCALES.keys())


def degree_to_midi(degree, root_note, scale, octave_shift=0):
    scale_size = len(scale)
    if scale_size == 0:
        raise ValueError("Scale must contain at least one degree")

    octave = degree // scale_size
    degree_index = degree % scale_size
    semitone = scale[degree_index] + (octave * 12) + (octave_shift * 12)
    return root_note + semitone
