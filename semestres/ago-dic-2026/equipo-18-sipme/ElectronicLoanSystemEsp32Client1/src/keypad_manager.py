from DIYables_MicroPython_Keypad import Keypad
from exceptions import LogoutException
import constants

class KeyPadManager:
    def __init__(
            self, 
            row_pins: list[int], 
            column_pins: list[int],
            keymap: list[str] = constants.keymap,
            ):
        self._row_pins = row_pins
        self._column_pins = column_pins
        self._keymap = keymap
        self._rows = len(row_pins)
        self._columns = len(column_pins)
        self._keypad = Keypad(keymap, row_pins, column_pins, self._rows, self._columns)
        self._logout_enabled = False

    def set_deadbounce(self, deadbounce: int = 2000):
        self._keypad.set_debounce_time(deadbounce)

    def set_logout_enabled(self, enabled: bool):
        self._logout_enabled = enabled

    def get_key(self):
        key = self._keypad.get_key()
        if self._logout_enabled and key == "#":
            raise LogoutException()
        return key