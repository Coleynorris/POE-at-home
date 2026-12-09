package scenarios;

import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// A horizontal run on one map row: `length` tiles of one kind from `column`, with at
// least the asked number of plain floor tiles before and after it.
record TileRun(int row, int column, int length) {
}
