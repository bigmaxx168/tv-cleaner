# TV Cleaner — adaptive icon brief

Give this to a design agent together with the current icon. It is a **correction**
brief: bring the existing mark to these numbers, do not invent a new one.

---

## What the mark is

A television, with a hand reaching out of the screen. The index finger points
straight up, leaning about 15° to the right, and passes in front of the top
frame stroke so its tip sits above the set. The fist stays inside the screen,
with three curled fingers cut out of its right side as real transparent slots.
Three short sparks sit above the finger tip.

Flat two-colour mark. Nothing else.

## Canvas and masks

| | Value |
| --- | --- |
| Layer canvas | 108 × 108 dp |
| Area the system always shows | centre 72 × 72 dp |
| Outer margin the system may crop or parallax | 18 dp on each side |
| Hard limit — anything outside is clipped | circle, diameter 72 dp, centre (54,54) |
| Recommended limit — survives every mask with margin | circle, diameter 66 dp, centre (54,54) |

Masks differ per launcher: a circle on Pixel, a squircle on MIUI, a rounded
square elsewhere. Design for the circle; it is the worst case.

The current mark reaches r = 35.5 dp at the spark tips, so it is valid but sits
at the edge. Pull the sparks inward and down by 2 dp if you want margin.

## Geometry, in dp on the 108 canvas

| Part | Size | Position |
| --- | --- | --- |
| TV frame | 48 × 36, corner radius 3, stroke 5 | x 30–78, y 38–74 |
| TV neck | 6 × 7 | x 51–57, y 73–80 |
| TV foot | 21 × 4.8, fully rounded ends | x 43.6–64.4, y 79.5–84.3 |
| Fist | 32 × 20, corner radius 8 | x 38–70, y 46–66 |
| Index finger | 8 thick, round cap | from (50,56) to (56,34) |
| Curled finger slots | 12 × 3.4, fully rounded, **transparent holes** | x 54–66, at y 47.6 / 53.2 / 58.8 |
| Spark, middle | 3 thick, round cap | (54,20) to (54,26) |
| Spark, left | 3 thick, round cap | (45,22.5) to (49,26.5) |
| Spark, right | 3 thick, round cap | (63,22.5) to (59,26.5) |

The finger must be visibly above the frame — at least 4 dp of it showing above
the top stroke — and its tip must clear the sparks by at least 2 dp.

## Colour

- Mark: `#000000`
- Background: `#D1FE17`

Two colours total. No tints, no gradients, no second shade of lime.

## Style

Solid fills. Flat. No gradients, no drop shadows, no inner glow, no bevel, no
3D, no screen reflection or glare inside the TV, no text, no watermark.

The only stroke in the mark is the TV frame. Everything else is a filled shape.

## Do not

- Draw rounded corners, a border, or a frame on the background layer.
- Let the background have any transparency.
- Let any part of the mark touch or cross the 72 dp circle.
- Shrink the mark below 46 dp wide — it stops reading as a television.
- Paint the curled-finger slots in lime. They must be transparent holes, or the
  Android 13 themed icon turns into a solid blob.
- Add a second hand, a remote, a play triangle, or any other element.

## Deliverables

1. `foreground` — 432 × 432 px PNG (108 dp at 4×), transparent background,
   black mark only.
2. `background` — solid `#D1FE17`, full bleed, no rounding, no alpha.
3. `monochrome` — 432 × 432 px PNG, one opaque colour on transparent, same safe
   zone. The system tints it on Android 13.

Optional preview: 512 × 512 px, full bleed, mark inside a circle of diameter
313 px centred on the canvas. This is the Play Store shape, where the mark may
be larger because no mask is applied.

## Self-check before delivering

1. Does the whole mark fit inside the circle of diameter 72 dp at (54,54)?
2. Is the background full bleed with no rounded corners and no alpha?
3. Is the finger tip at least 2 dp clear of the sparks, and at least 4 dp above
   the frame?
4. Are the three finger slots transparent holes rather than lime paint?
5. Are there exactly two colours?
6. Shrink to 48 px wide. Does it still read as a television with a hand coming
   out of it? If not, thicken the frame and the finger, do not add detail.

## If you are an image model

Render one flat 512 × 512 image: lime `#D1FE17` background, pure black mark,
mark inside a centred circle of diameter 313 px, no gradient, no shadow, no
perspective, no texture, no text. Then hand the result to a vector or layer
step for the adaptive-icon split.
