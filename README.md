# Fire simulation

Fire spreading through a forest grid: each step, every burning cell turns to ash and sets each of its 4 neighbouring trees on fire with the configured probability.

## Requirements

JDK 17 or later. No dependencies.

## Compile

From the project root:

```sh
javac -d bin $(find src -name '*.java')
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

`config_cli.txt` is a small grid that is readable in the console. `config.txt` is a large one (5000 x 3000) meant for the window. In the window, the side panel edits the configuration and saves it to the file on Reset.

## Authorship

- The simulation core (`fr.alexandreleborgne.fire.core`: configuration parsing, forest model, fire propagation and step history) is hand-coded, with minor AI-assisted changes driven by the GUI's needs (moving between steps, highlighting the next fires, grid size limit).
- The graphical interface (`fr.alexandreleborgne.fire.gui`) was developed with the assistance of Claude Code.
