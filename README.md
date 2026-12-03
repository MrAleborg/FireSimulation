# Fire simulation

Fire spreading through a forest grid: each step, every burning cell turns to ash and sets each of its 4 neighbouring trees on fire with the configured probability.

## Requirements

JDK 17 or later. No dependencies.

## Compile

From the project root:

```sh
javac -d bin $(find src -name '*.java')
```

### Executable jar

After compiling:

```sh
jar --create --file fire-simulation.jar --main-class fr.alexandreleborgne.fire.app.App -C bin .
```

Run it like the commands below, with `java -jar fire-simulation.jar` in place of `java -cp bin fr.alexandreleborgne.fire.app.App`:

```sh
java -jar fire-simulation.jar config.txt
java -jar fire-simulation.jar --cli config_cli.txt
```

## Run

Window (default): compute the steps, then play, pause or browse them. Mouse wheel zooms, drag pans, double-click fits the grid.

```sh
java -cp bin fr.alexandreleborgne.fire.app.App config.txt
```

CLI (`--cli`): prints the initial and final forest and the number of steps.

```sh
java -cp bin fr.alexandreleborgne.fire.app.App --cli config_cli.txt
```

### Colors in the window

| Color | Cell state |
|-------|------------|
| Green | Tree |
| Grey | Ash: the cell has burned |
| Dark orange | Fire: burning at this step |
| Light orange | Catching fire: a tree that burns at the next step |
| Dark grey | Background, outside the grid |

When zoomed out so far that a cell would be smaller than 4 pixels, each drawn square covers a block of cells and shows its most severe state (fire, then catching fire, then ash, then tree), so small fires stay visible.

## Configuration file

```
height: 20
width: 40
fires: (0,1), (3,3), (6,8)
propagation: 0.55
```

- `height`, `width`: grid size in cells, greater than 0, with `height * width <= 40,000,000`.
- `fires`: starting fires as `(x,y)`, with `0 <= x < width` and `0 <= y < height`.
- `propagation`: probability, from 0 to 1, that a fire spreads to a neighbouring tree.

`config_cli.txt` is a small grid that is readable in the console. `config.txt` is a large one (500 x 300) meant for the window. `config_large.txt` (5000 x 3000, 10 fires) shows how the window handles a big grid. In the window, the side panel edits the configuration and saves it to the file on Reset.

## Authorship

- The simulation core (`fr.alexandreleborgne.fire.core`: configuration parsing, forest model, fire propagation and step history) is hand-coded, with minor AI-assisted changes driven by the GUI's needs (moving between steps, highlighting the next fires, grid size limit).
- The graphical interface (`fr.alexandreleborgne.fire.gui`) was developed with the assistance of Claude Code.
