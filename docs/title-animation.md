# GUI-scaled title animations

Starting with 4.1.0, a startup pack can draw a transparent sprite sheet over its intro and hand off to Minecraft's logo. The sheet follows the GUI scale even when the background is cropped to fill a wide or tall window. Packs with a title screen loop use their existing loop instead.

## Example

Place a transparent PNG at `title/sheet.png` beside the `intro/` folder in your ZIP or unpacked pack. Add the following object to `intro_pack.json`. This example uses five cells of a three-column, two-row sheet. The intro needs to last at least 2.7 seconds.

```json
{
  "id": "sample_title",
  "name": "Sample Title",
  "fps": 30,
  "title_animation": {
    "columns": 3,
    "rows": 2,
    "frames": 5,
    "fps": 10,
    "width": 256,
    "height": 64,
    "offset_x": 0,
    "offset_y": -8,
    "start_ms": 2000,
    "handoff_ms": 2500,
    "blend_ms": 200
  }
}
```

- **Grid** — Use equal cells, left to right and then top to bottom. The PNG dimensions must divide evenly by the column and row counts. Unused cells go at the end. The sheet plays once at its own 1–120 FPS and holds the last frame.
- **Placement** — Width and height are GUI units per cell. The cell is centered horizontally with its top at the vanilla logo's top edge. Positive offsets move it right and down. For a 256 × 64 cell at offset Y −8, put the 256 × 44 Minecraft logo region eight units below the top of the cell. Leave room for any motion above it.
- **Timing** — Start and handoff are absolute milliseconds from the beginning of the intro. During the blend, the vanilla logo fades in over the sheet. Match the final pose to the logo and keep any extra artwork clear of the blend. The sheet disappears when the blend ends. Use zero for an instant switch. Finish the blend before the intro ends.

## Supporting older versions

Keep title-free frames in `intro/` if you only target 4.1.0+. For older clients, bake the animation into those frames and put clean copies of just the affected frames in `title/background/` with matching filenames. For example, `title/background/frame_0061.jpg` replaces `intro/frame_0061.jpg` only when the sheet loads. Include clean copies through the last intro frame so the menu fade never shows a second logo.

If the sheet is missing, the grid is uneven, or the timeline is invalid, the player uses the ordinary intro frames. Test with F6 and at least two GUI scales before submitting.
