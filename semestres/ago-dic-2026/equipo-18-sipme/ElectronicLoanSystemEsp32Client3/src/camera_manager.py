import camera

class CamaraManager:
    def __init__(self) -> None:
        self._camera = None

    def init_cam(self):
        self.deinit_cam()

        self._camera = camera.init(
            0,
            d0=4, d1=5, d2=18, d3=19,
            d4=36, d5=39, d6=34, d7=35,
            format=camera.GRAYSCALE,
            framesize=camera.FRAME_QVGA,
            xclk_freq=getattr(camera, "XCLK_10MHz", 10000000),
            href=23, vsync=25, reset=-1, pwdn=-1,
            sioc=27, siod=26, xclk=21, pclk=22,
            fb_location=camera.PSRAM,
        )

        if not self._camera:
            raise Exception("Error to init camera")

    def deinit_cam(self):
        try:
            camera.deinit()
        except Exception:
            pass
        self._camera = None

    def capture(self):
        return camera.capture()