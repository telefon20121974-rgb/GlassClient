glass.log("Glass Client script loaded");

let ticks = 0;
glass.onTick(() => {
    ticks++;
    if (ticks % 200 !== 0) return;

    const position = glass.getPosition();
    if (position) {
        glass.log(
            "FPS " + glass.getFps() +
            " | XYZ " +
            Math.floor(position.x) + " " +
            Math.floor(position.y) + " " +
            Math.floor(position.z)
        );
    }
});
