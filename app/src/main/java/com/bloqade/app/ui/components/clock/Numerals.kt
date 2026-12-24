package com.bloqade.app.ui.components.clock

// Coordinates in dot pitches. Hours and minutes share a cell width but
// have different heights. Curved shoulders and the flag of 1 use half steps.
internal data class Dot(val x: Float, val y: Float, val scale: Float = 1f)

private fun glyph(vararg rows: String): List<Dot> = buildList {
    rows.forEachIndexed { y, row ->
        row.forEachIndexed { x, c -> if (c == '#') add(Dot(x.toFloat(), y.toFloat())) }
    }
}

private fun oval(last: Int): List<Dot> = buildList {
    for (y in 1 until last) {
        add(Dot(.18f, y.toFloat()))
        add(Dot(3.82f, y.toFloat()))
    }
    for (x in 1..3) {
        add(Dot(x + .08f, 0f))
        add(Dot(x - .08f, last.toFloat()))
    }
}

private fun one(last: Int): List<Dot> = buildList {
    add(Dot(1.62f, 1.05f))
    add(Dot(2.15f, .36f, .8f))
    for (y in 0..last) add(Dot(3f, y.toFloat()))
    add(Dot(2f, last.toFloat()))
    add(Dot(4f, last.toFloat()))
}

internal val hours = listOf(
    oval(5),
    one(5),
    glyph(".###.", "#...#", "...#.", "..#..", ".#...", "#####"),
    glyph("####.", "....#", "..##.", "....#", "....#", "####."),
    glyph("...#.", "..##.", ".#.#.", "#..#.", "#####", "...#."),
    glyph("#####", "#....", "####.", "....#", "#...#", ".###."),
    glyph(".###.", "#....", "####.", "#...#", "#...#", ".###."),
    glyph("#####", "....#", "...#.", "..#..", ".#...", ".#..."),
    glyph(".###.", "#...#", ".###.", "#...#", "#...#", ".###."),
    glyph(".###.", "#...#", "#...#", ".####", "....#", ".###.")
)

internal val minutes = listOf(
    oval(6),
    one(6),
    glyph(".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"),
    glyph("####.", "....#", "....#", "..##.", "....#", "....#", "####."),
    glyph("...#.", "..##.", ".#.#.", "#..#.", "#####", "...#.", "...#."),
    glyph("#####", "#....", "#....", "####.", "....#", "....#", "####."),
    glyph("..##.", ".#...", "#....", "####.", "#...#", "#...#", ".###."),
    glyph("#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."),
    glyph(".###.", "#...#", "#...#", ".###.", "#...#", "#...#", ".###."),
    glyph(".###.", "#...#", "#...#", ".####", "....#", "...#.", ".##..")
)
