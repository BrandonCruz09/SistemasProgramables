from machine import Pin, PWM
import time

# Configurar el pin PWM a 50 Hz
servo = PWM(Pin(19))
servo.freq(50)

# Función auxiliar para enviar el ancho de pulso en microsegundos (us)
def set_servo_us(us):
    # En MicroPython, duty_ns() acepta nanosegundos (us * 1000)
    servo.duty_ns(us * 1000)

try:
    print("Girando en un sentido...")
    set_servo_us(1300)  # Menor a 1500 us
    time.sleep(2)

    print("Deteniendo...")
    set_servo_us(1500)  # Zona de paro / neutral
    time.sleep(1)

    print("Girando en sentido contrario...")
    set_servo_us(1700)  # Mayor a 1500 us
    time.sleep(2)

    print("Deteniendo motor...")
    set_servo_us(1500)

except KeyboardInterrupt:
    set_servo_us(1500)
    servo.deinit()
