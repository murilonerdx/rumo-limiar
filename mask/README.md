# Limiar Light: mask with red light

Two dim red LEDs over your closed eyes. They fade in and out slowly when the Limiar app thinks you are in REM sleep, along with the sound you trained.

**Do not use** if you or a close relative has ever had epilepsy or a seizure, or if lights give you migraine or discomfort. This is a prototype: ask someone with electronics experience to check it before you power it on.

## How it works

1. The watch measures movement and heart rate.
2. The phone estimates REM and decides when to act.
3. The phone tells the box over Bluetooth.
4. The box lights the LEDs: 3 waves of 2 seconds. The sound plays at the same time.

The box stays on the bedside table. The mask only holds two LEDs and thin wires, with **no battery near the face**.

## Parts

| Part | Quantity | Note |
|---|---|---|
| ESP32-C3 SuperMini | 1 | With USB-C |
| 5 mm **diffused** red LED | 2 | Ordinary, about 620 to 630 nm. Do not use high-brightness LEDs |
| 1 kΩ resistor, 1/4 W | 2 | One per LED. **Never connect without them** |
| 12 x 12 mm push button | 1 | |
| Thin, flexible 3-wire cable | 1.5 m | |
| 3-pin connector that releases when pulled | 1 pair | Sits near the mask |
| Heat-shrink tubing | – | Insulates every joint |
| Contoured sleep mask (with eye cups) | 1 | The cups keep the fabric away from the eyes |
| Certified 5 V USB charger and USB-C cable | 1 | |
| M3 x 16 screws | 2 | |
| Rubber feet, 10 x 2 mm | 4 | |
| Cable tie, 2.5 mm | 1 | |
| Sewing thread | – | |

## Wiring

| From | To |
|---|---|
| GPIO4 | 1 kΩ resistor, then the long leg of the left LED |
| GPIO5 | 1 kΩ resistor, then the long leg of the right LED |
| Short leg of both LEDs | GND |
| GPIO3 | One side of the button |
| Other side of the button | GND |

The resistors go inside the box. They limit each LED to about 1.4 mA, less than a tenth of what it can take. So the light stays dim even if the program fails.

Pin order changes between manufacturers. Follow the numbers printed on **your** board.

## Flash the board

**On Windows:** open `flash.bat`, connect the board and follow the screen.

**Or with the Arduino IDE**, if you want to change the program:

1. Install the Arduino IDE. In **Boards Manager**, install **esp32 by Espressif Systems**, version **3.1.1**.
2. Open `LimiarLight/LimiarLight.ino`.
3. Under **Tools**, choose the **ESP32C3 Dev Module** board and **USB CDC On Boot: Enabled**.
4. Choose the port and click **Upload**. If it does not upload, hold BOOT, tap RESET and release BOOT.
5. Open the **Serial Monitor** at 115200 and tap RESET. It should say "Limiar Light ready".

## Print

Files are in `3d/`. The name says how many copies (`x2` = two) and the material: PETG, or TPU where noted. About 33 g of PETG and 7 g of TPU, no supports.

**Measure first.** The model assumes a 22.5 x 18 mm board without pin headers, a 12 x 12 x 7.3 mm button and a 3 mm thick mask. **Print one light cup, one cover and one ring first** to check the fit. In the slicer, check the engraved letters on the lid.

## Assemble

1. **Test it loose on the table first**, with the LEDs away from your eyes.
2. Solder the resistors, button and cable. Insulate every joint.
3. Fit the board and button in the box, hold the cable with the cable tie and close it with the screws from below.
4. With the mask on, mark the center of each closed eye. **Take the mask off** and make an 8 mm cross cut there.
5. Push the cup through from the outside, insert the LED from the outside and close it with the soft cover. Sew the soft ring on the inside, with the knots facing out.
6. Run the cable along the temple and **over the top of your head** to the bedside table. Never around your neck.
7. Place the connector about 15 cm from the mask, without latch, glue or tape. It should release with a light pull.
8. Before sleeping, blink with the mask on: if anything touches your lashes or eyelids, do not use it.

## Use

1. In the app: **Settings > Light mask > Search for the mask**.
2. With your eyes closed, in the dark, tap **Test the light**. Adjust until it is barely noticeable.
3. Start the night as usual. During training, light and sound come together.
4. The box button turns the light off for 8 hours. Another press unlocks it.

If the light wakes you, report it in the morning: the app lowers the brightness. In total darkness, if 100 is still too dim, replace the resistors with 470 Ω, no less.

## Fixed limits in the board

The app cannot exceed them:

- 1 wave every 2 seconds, never fast flashing. The reference for seizure risk is 3 per second or more.
- At most 10 seconds per cue, followed by a rest.
- If Bluetooth drops, the light turns off.

These limits should reduce the risk, but do not eliminate it.

## What was tested

- **Yes:** the program compiles for the board; the light rule passed a 3-hour simulation with random requests; the app passed simulated nights.
- **No:** nothing has been built. Brightness through the eyelid, Bluetooth range, comfort and fit still need to be checked with real parts.

To repeat the light test: `g++ -O2 -o light test/test.cpp && ./light`
