import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class Validator {
    // ===== Dữ liệu đọc từ file .in =====
    static int mapWidth;
    static int mapHeight;
    static int parentWidth;
    static int parentHeight;
    static char[][] originalMap;// originalMap[currentRow][currentColumn] = currentTag
    static Map<Character, String> labelNameByTag = new HashMap<>();

    // ===== Dữ liệu trong lúc kiểm tra output =====
    static int[][] coverageCount; // coverageCount[currentRow][currentColumn] = số lần ô bị phủ
    static boolean hasOverlap = false;
    static boolean hasWrongLabel = false;
    static boolean hasMissingCells = false;
    static int rectangleCount = 0;
    static long totalRectangleArea = 0;

    // Một hình chữ nhật = một dòng output
    static class Rectangle {
        int rectangleStartColumn;
        int rectangleStartRow;
        int rectangleWidth;
        int rectangleHeight;
        String rectangleLabelName;
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 2) {
            fail("usage: java Validator <input-file> <output-file>");
        }
        String inputPath = args[0];
        String outputPath = args[1];
        readInputFile(inputPath);
        coverageCount = new int[mapHeight][mapWidth];
        readAndCheckOutputFile(outputPath);
        checkAllCellsCovered();
        printResult();
    }

    // Bước 1: đọc file .in
    static void readInputFile(String inputPath) throws IOException {
        List<String> lines = Files.readAllLines(Paths.get(inputPath));
        String[] headerParts = lines.get(0).trim().split(",");
        mapWidth = Integer.parseInt(headerParts[0]);
        mapHeight = Integer.parseInt(headerParts[1]);// bỏ qua [2] và [5] vì vị trí 2, 5 là đọc cho phần Z, mà trong 2D
                                                     // thì Z gán sẵn là 1
        parentWidth = Integer.parseInt(headerParts[3]);
        parentHeight = Integer.parseInt(headerParts[4]);

        int lineIndex = 1;
        while (!lines.get(lineIndex).trim().isEmpty()) {
            String[] pair = lines.get(lineIndex).trim().split(",");
            labelNameByTag.put(pair[0].charAt(0), pair[1]);
            lineIndex++;
        }
        lineIndex++; // bỏ qua dòng trống

        originalMap = new char[mapHeight][];
        for (int currentRow = 0; currentRow < mapHeight; currentRow++) {
            originalMap[currentRow] = lines.get(lineIndex + currentRow).trim().toCharArray();
        }
    }

    // Bước 2: đọc từng dòng output và kiểm tra từng hình
    static void readAndCheckOutputFile(String outputPath) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(Paths.get(outputPath))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                line = line.trim();
                if (line.isEmpty())
                    continue;

                Rectangle rectangle = parseRectangleLine(line, lineNumber);
                boolean rectangleInsideMap = isRectangleInsideMap(rectangle);
                if (!rectangleInsideMap) {
                    fail("line " + lineNumber + ": rectangle is outside the map or has non-positive size");
                }

                boolean rectangleInsideParent = isRectangleInsideParent(rectangle);
                if (!rectangleInsideParent) {
                    fail("line " + lineNumber + ": rectangle crosses a parent region boundary");
                }

                long rectangleArea = (long) rectangle.rectangleWidth * rectangle.rectangleHeight;
                totalRectangleArea += rectangleArea;
                if (totalRectangleArea > (long) mapWidth * mapHeight) {
                    fail("line " + lineNumber + ": total rectangle area is larger than the number of map cells");
                }

                paintRectangle(rectangle);
                rectangleCount++;
            }
        }
    }

    static Rectangle parseRectangleLine(String line, int lineNumber) {
        String[] parts = line.split(",", -1);
        if (parts.length != 5) {
            fail("line " + lineNumber + ": expected 5 fields but found " + parts.length);
        }

        Rectangle rectangle = new Rectangle();
        try {
            rectangle.rectangleStartColumn = Integer.parseInt(parts[0].trim());
            rectangle.rectangleStartRow = Integer.parseInt(parts[1].trim());
            rectangle.rectangleWidth = Integer.parseInt(parts[2].trim());
            rectangle.rectangleHeight = Integer.parseInt(parts[3].trim());
        } catch (NumberFormatException e) {
            fail("line " + lineNumber + ": x, y, width and height must be integers");
        }

        rectangle.rectangleLabelName = parts[4].trim();
        if (!labelNameByTag.containsValue(rectangle.rectangleLabelName)) {
            fail("line " + lineNumber + ": unknown label '" + rectangle.rectangleLabelName + "'");
        }
        return rectangle;
    }

    static boolean isRectangleInsideMap(Rectangle rectangle) {
        if (rectangle.rectangleWidth <= 0 || rectangle.rectangleHeight <= 0) {
            return false;
        }
        if (rectangle.rectangleStartColumn < 0 || rectangle.rectangleStartRow < 0) {
            return false;
        }
        long endColumnExclusive = (long) rectangle.rectangleStartColumn + rectangle.rectangleWidth;
        long endRowExclusive = (long) rectangle.rectangleStartRow + rectangle.rectangleHeight;
        if (endColumnExclusive > mapWidth || endRowExclusive > mapHeight) {
            return false;
        }
        return true;
    }

    static boolean isRectangleInsideParent(Rectangle rectangle) {
        int parentStartColumn = (rectangle.rectangleStartColumn / parentWidth) * parentWidth;
        int parentEndColumnExclusive = parentStartColumn + parentWidth;
        int parentStartRow = (rectangle.rectangleStartRow / parentHeight) * parentHeight;
        int parentEndRowExclusive = parentStartRow + parentHeight;
        int endColumnExclusive = rectangle.rectangleStartColumn + rectangle.rectangleWidth;
        int endRowExclusive = rectangle.rectangleStartRow + rectangle.rectangleHeight;
        if (endColumnExclusive > parentEndColumnExclusive || endRowExclusive > parentEndRowExclusive) {
            return false;
        }
        // TODO: parentStartColumn, parentEndColumnExclusive, parentStartRow,
        // parentEndRowExclusive
        // Ví dụ minh họa: bản đồ 8 cột x 6 hàng, parentWidth = 4, parentHeight = 3
        // Hình cần kiểm tra: "2,0,2,3"
        // rectangleStartColumn = 2, rectangleStartRow = 0
        // rectangleWidth = 2, rectangleHeight = 3
        // Tự tay tính ra cac gia tri parent theo công thức trên, kem theo các giá trị
        // end để so sánh
        return true;
    }

    static void paintRectangle(Rectangle rectangle) {
        int endColumnExclusive = rectangle.rectangleStartColumn + rectangle.rectangleWidth;
        int endRowExclusive = rectangle.rectangleStartRow + rectangle.rectangleHeight;

        for (int currentRow = rectangle.rectangleStartRow; currentRow < endRowExclusive; currentRow++) {
            for (int currentColumn = rectangle.rectangleStartColumn; currentColumn < endColumnExclusive; currentColumn++) {
                coverageCount[currentRow][currentColumn]++;
                if (coverageCount[currentRow][currentColumn] > 1) {
                    hasOverlap = true;
                }

                char currentTag = originalMap[currentRow][currentColumn];
                if (!labelNameByTag.get(currentTag).equals(rectangle.rectangleLabelName)) {
                    hasWrongLabel = true;
                }
            }
        }
    }

    // Bước 3: sau khi tô xong, tìm ô chưa được phủ
    static void checkAllCellsCovered() {
        for (int currentRow = 0; currentRow < mapHeight; currentRow++) {
            for (int currentColumn = 0; currentColumn < mapWidth; currentColumn++) {
                if (coverageCount[currentRow][currentColumn] == 0) {
                    hasMissingCells = true;
                }
            }
        }
    }

    // Bước 4: in kết quả
    static void printResult() {
        if (hasOverlap) {
            fail("some cells are covered more than once");
        }
        if (hasWrongLabel) {
            fail("some rectangle covers cells with a different label");
        }
        if (hasMissingCells) {
            fail("some cells are not covered by any rectangle");
        }

        long totalCells = (long) mapWidth * mapHeight;
        double compressionRatio = (double) rectangleCount / totalCells;
        System.out.println(String.format(Locale.US, "PASS regions=%d cells=%d ratio=%.4f",
                rectangleCount, totalCells, compressionRatio));
    }

    static void fail(String message) {
        System.out.println("FAIL " + message);
        System.exit(1);
    }
}
