class ActivityMenuState:
    OPTIONS = [
        ("1. Pedir prestamo", 3),
        ("2. Devolver prestamo", 4),
    ]

    def __init__(self, auth_service, display, keypad):
        self._auth_service = auth_service
        self._display = display
        self._keypad = keypad
        self._selected_index = 0

    def _draw_base(self):
        user = self._auth_service.get_user()
        user_name = f"{user.get('name', '')} {user.get('lastName', '')}".strip() if isinstance(user, dict) else "Usuario"
        control_number = self._auth_service.get_control_number()
        self._display.draw_authenticated_base(user_name, control_number)

    def redraw(self):
        self._draw_base()
        labels = [opt[0] for opt in self.OPTIONS]
        self._display.draw_activity_menu(labels, self._selected_index)

    def start(self) -> int:
        self.redraw()
        labels = [opt[0] for opt in self.OPTIONS]

        while True:
            key = self._keypad.get_key()
            if not key:
                continue

            if key == "1":
                return 2
            elif key == "2":
                return 3
            elif key == "A":
                self._selected_index = (self._selected_index + 1) % len(self.OPTIONS)
                self._display.update_activity_menu(labels, self._selected_index)
            elif key == "B":
                self._selected_index = (self._selected_index - 1) % len(self.OPTIONS)
                self._display.update_activity_menu(labels, self._selected_index)
            elif key == "C":
                return self.OPTIONS[self._selected_index][1]
