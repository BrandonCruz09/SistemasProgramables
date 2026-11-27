import requests


class Request:
    """Realiza peticiones HTTP desde el ESP32."""

    @staticmethod
    def post_raw(url: str, raw_bytes: bytes, content_type: str = "application/octet-stream", timeout: int = 5):
        """Envia bytes crudos mediante POST HTTP."""
        try:
            return requests.post(
                url,
                data=raw_bytes,
                headers={"Content-Type": content_type},
                timeout=timeout,
            )
        except TypeError:
            return requests.post(
                url,
                data=raw_bytes,
                headers={"Content-Type": content_type},
            )
