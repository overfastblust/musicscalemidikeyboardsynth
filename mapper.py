ROW3_KEYS = ["z", "x", "c", "v", "b", "n", "m", ",", ".", "/"]
ROW2_KEYS = ["a", "s", "d", "f", "g", "h", "j", "k", "l", ";", "'"]
ROW1_KEYS = ["q", "w", "e", "r", "t", "y", "u", "i", "o", "p", "[", "]"]

ALL_KEYS = ROW3_KEYS + ROW2_KEYS + ROW1_KEYS

KEY_TO_DEGREE = {key: degree for degree, key in enumerate(ALL_KEYS)}
