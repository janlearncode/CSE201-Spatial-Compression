import java.util.ArrayList;
import java.util.HashMap;
import java.util.Scanner;

public class Main {
    static Scanner sc = new Scanner(System.in);
    static StringBuilder sb = new StringBuilder();
    // input trông như này:
    /*
     * 4,4,1,4,4,1
     * A,sea
     * B,land
     * 
     * BBAB
     * AAAA
     * BABB
     * AAAB
     * 
     */

    public static void main(String[] args) throws Exception {

        // Step 1.3 - nhảy về main, gọi hồn readMapInput() - check nó
        // ## 1 - gọi hàm đọc input, lấy object MapData trả về
        MapData mapInput = readMapInput(); // ở readMapInput cần có throwsException
        // nên main cũng tương tự

        // // ## 1.1 - test thử coi dữ liệu có store đúng không
        // System.err.println(mapInput.mapWidth);
        // System.err.println(mapInput.labelNameByTag);
        // System.err.println(mapInput.mapRows[0]);

        // ## 2 - đưa mapInput vào comPress để xử lý
        compressMap(mapInput);

        // ## 3 - in result
        System.out.println(sb);

    }

    // Step 1.3.2 - đi tới compressMap và writeRectangle afterwards

    // Step 1: tạo 1 class object chứa info của input vào, gọi nó là MapData
    static class MapData {
        int mapWidth;
        int mapHeight;
        int parentWidth;
        int parentHeight;
        // constructor

        String[] mapRows;

        public MapData(int mapWidth, int mapHeight, int parentWidth, int parentHeight) {
            this.mapWidth = mapWidth;
            this.mapHeight = mapHeight;
            this.parentWidth = parentWidth;
            this.parentHeight = parentHeight;
        }

        // thêm labelNameByTag vô đây
        // tạo 1 HashMap với Key là A, B, value là String
        // để khi gặp input map toàn A với B thực tế là biết cái nào là sea, nào land để
        // tra cứu
        HashMap<Character, String> labelNameByTag = new HashMap<>();
    }

    // Step 1.2: tạo 1 cái hàm đọc input đế nhét nd input store vào mapData
    static MapData readMapInput() throws Exception {
        // TODO: Đọc input

        // ## 1 - đọc các thông số của map trước, và parent
        String firstLine = sc.nextLine();

        // DEBUG - xem Scanner thực sự đọc được dòng nào
        // System.err.println("firstLine = [" + firstLine + "]");

        // lấy số dấu phẩy là số phần tử (length) của mảng chứa thông tin về map
        String[] mapDimensions = firstLine.split(",");
        // store từng giá trị khi nhập
        int mapWidth = Integer.parseInt(mapDimensions[0]);
        int mapHeight = Integer.parseInt(mapDimensions[1]);

        int parentWidth = Integer.parseInt(mapDimensions[3]);
        int parentHeight = Integer.parseInt(mapDimensions[4]);

        // tạo object để chứa data, quẳng 4 cái vừa đọc vô
        MapData mapInput = new MapData(mapWidth, mapHeight, parentWidth, parentHeight);

        // ## 2 - đọc đến labelNameByTag
        // while check coi còn dòng để đọc không
        while (sc.hasNextLine()) {
            String currentLine = sc.nextLine(); // lấy dòng hiện tại

            if (currentLine.trim().isEmpty()) { // bỏ khoảng trắng ở hai đầu
                // bỏ xong trống không thì chuỗi rỗng, out
                break;
            }

            String[] labelParts = currentLine.split(",", 2); // tách dấu phẩy ra
            // là từ "A,sea" thành A sea, A là index 0, sea là index 1 trong labelParts
            // labelParts có role như là 1 mảng store tạm, nơi chứa thật là thằng
            // HashMap labelNameByTag

            char currentTag = labelParts[0].charAt(0);
            // cần thêm charAt vì vậy mới chuyển nó thành Character quẳng vô hashMap được
            String labelName = labelParts[1];

            mapInput.labelNameByTag.put(currentTag, labelName); // rồi quẳng tụi nó vô Hash
        } // HẾT WHILE ĐỌC LABEL

        // ## 3 - Đọc đúng mapHeight hàng bản đồ
        mapInput.mapRows = new String[mapInput.mapHeight];

        for (int currentRow = 0; currentRow < mapInput.mapHeight; currentRow++) {

            mapInput.mapRows[currentRow] = sc.nextLine();
        }

        // ## 4 - Trả dữ liệu đã đọc về main
        return mapInput;
    }

    // Step 2: tạo 1 cái function, nhận MapData truyền vào và thực hiện thuật toán
    // nén,
    /*
     * void Compressed( nhét Map Data) {
     * run abc
     * run xong gọi write ra nhận result
     * writeRectangle ();
     * }
     * 
     */
    static void compressMap(MapData mapInput) {

        // ## 2 - duyệt từng parent theo chiều cao rồi chiều rộng của map
        /*
         * 2 for lồng nhau vì:
         * Vòng ngoài giữ một hàng parent. Vòng trong đi hết các parent nằm ngang trên
         * cùng
         * hàng ấy. Sau đó vòng ngoài chuyển sang hàng parent tiếp theo.
         */
        for (int parentStartRow = 0; parentStartRow < mapInput.mapHeight; parentStartRow += mapInput.parentHeight) {
            // parentStartRow = parentStartRow + mapInput.parentHeight;
            // Tức nhảy xuống parent kế tiếp, không phải hàng kế tiếp.

            for (int parentStartColumn = 0; parentStartColumn < mapInput.mapWidth; parentStartColumn += mapInput.parentWidth) {

                // ## 2.1 - test xem đang đứng ở parent nào
                // System.err.println("Parent: "
                // + parentStartColumn + "," + parentStartRow);

                // ## 2.2 - thử nén parent hiện tại theo hai hướng
                // lôi cổ 2 thằng arrayList rectangle store được ở môi lần scan ra solo
                // Plan A - quét ngang trước
                ArrayList<Rectangle> rectanglesHorizontal = compressRegionGreedy(mapInput, parentStartRow,
                        parentStartColumn, false);
                // Plan B - quét dọc trước
                ArrayList<Rectangle> rectanglesVertical = compressRegionGreedy(mapInput, parentStartRow,
                        parentStartColumn,
                        true);

                // ## 2.3 - chọn phương án có số rectangle ít hơn
                ArrayList<Rectangle> selectedRectangles;

                if (rectanglesHorizontal.size() <= rectanglesVertical.size()) {

                    // Plan A thắng hoặc hòa, lấy nó
                    selectedRectangles = rectanglesHorizontal;

                } else {

                    // Lấy Plan B có ít rectangle hơn
                    selectedRectangles = rectanglesVertical;

                }
                // Mỗi khi có một rectangle hoàn chỉnh:
                // gọi writeRectangle(...)
                // ## 2.4 - xuất các rectangle của phương án được chọn
                for (Rectangle currentRectangle : selectedRectangles) {

                    writeRectangle(
                            currentRectangle.rectangleStartColumn,
                            currentRectangle.rectangleStartRow,
                            currentRectangle.rectangleWidth,
                            currentRectangle.rectangleHeight,
                            currentRectangle.rectangleLabelName);

                }

            }

        }
    }

    // Step 2.1 - tạo object lưu thông tin một rectangle để so sánh các phương án
    // như mapData lưu cả map, rectangle lưu 1 rec scan ra được
    // vì có phát sinh trong quá trình brainstorm:
    /*
     * hướng 1: scan ngang trước, dọc sau, với dọc gióng xuống = length của ngang
     * hướng 2: dọc trước, ngang sau tương tự
     * 
     * => trong 1 số trường hợp, hướng 1 hoặc 2 sẽ cho scan ra được số rec ít hơn
     * do đó, sẽ cho function nén chạy 2 lần theo 2 hướng đấy để so sánh result
     * 
     * mà vì chưa chốt result nào ngon hơn để store vô sb mà in, nên cần 1 object
     * store
     * data của phần rec mới scan ra được từ 2 hướng để so sánh trước khi chốt =>
     * Step 2.1
     * 
     */

    static class Rectangle {
        int rectangleStartColumn;
        int rectangleStartRow;
        int rectangleWidth;
        int rectangleHeight;
        String rectangleLabelName;

        Rectangle(int rectangleStartColumn, int rectangleStartRow,
                int rectangleWidth, int rectangleHeight,
                String rectangleLabelName) {

            this.rectangleStartColumn = rectangleStartColumn;
            this.rectangleStartRow = rectangleStartRow;
            this.rectangleWidth = rectangleWidth;
            this.rectangleHeight = rectangleHeight;
            this.rectangleLabelName = rectangleLabelName;
        }
    }

    // Step 2.2: trong function nén, sẽ nhét thêm 1 cái function lưu rectangle vừa
    // mới nén
    // có tên là writeRectangle - nó cũng sẽ có vai trò lưu format in luôn
    // hình dung sẽ là như này:
    static void writeRectangle(
            int rectangleStartColumn,
            int rectangleStartRow,
            int rectangleWidth,
            int rectangleHeight,
            String rectangleLabelName) {

        /*
         * role:
         * Nó không tính toán hình chữ nhật, không tìm ô A/B, cũng không đọc input.
         * Nó chỉ nhận một hình chữ nhật đã được tính xong và ghi lại thành:
         * x,y,width,height,label
         * 
         */

        // TODO: In đúng định dạng đề yêu cầu

        // ## 1 - lấy 5 thông số của rectangle, append vào sb theo format đề
        sb.append(rectangleStartColumn).append(",")
                .append(rectangleStartRow).append(",")
                .append(rectangleWidth).append(",")
                .append(rectangleHeight).append(",")
                .append(rectangleLabelName).append("\n");
    }

    // Step 2.3 - nén một vùng map bằng Greedy theo hướng được truyền vào
    // tạo 1 array list chứa các kết quả nén được ra, body của nó là thuật toán nénn
    // chính

    static ArrayList<Rectangle> compressRegionGreedy(
            MapData mapInput,
            int parentStartRow,
            int parentStartColumn,
            boolean verticalFirst) {

        // ## 1 - tạo danh sách lưu các rectangle tìm được
        ArrayList<Rectangle> rectangles = new ArrayList<>();

        // ## 2 - xác định giới hạn của parent hiện tại
        int parentEndRow = parentStartRow + mapInput.parentHeight;
        int parentEndColumn = parentStartColumn + mapInput.parentWidth;

        // ## 3- tạo bảng đánh dấu, mỗi vị trí ứng với một ô của map,
        // lấy length ngang dọc của hashMap để dựng lên
        boolean[][] usedCells = new boolean[mapInput.parentHeight][mapInput.parentWidth];
        // vì input được store trong mapData sẽ trông như này:
        /*
         * mapRows[0] = "BBAB"
         * mapRows[1] = "AAAA"
         * mapRows[2] = "BABB"
         * mapRows[3] = "AAAB"
         * 
         */
        // mảng hai chiều trên sẽ check từng vị trí một như này:
        /*
         * usedCells[0][0]: hàng 0, cột 0. tương ứng = B, tương ứng, chứ cái value nó
         * không = B
         * usedCells[0][1]: hàng 0, cột 1. = B
         * usedCells[2][3]: hàng 2, cột 3. = B
         * 
         * mặc định sẽ - false hết khi chưa scan qua lần nào
         * nếu từng scan qua thì thằng usedCell tại index đó sẽ true, nhằm tránh overlap
         * là sẽ gom đứa nào đang false
         * 
         * và tất nhiên và khi mảng này true hết, compressor sẽ dừng
         */
        // ## 4 - quyết định thứ tự duyệt ô theo verticalFirst
        int outerSize = mapInput.parentHeight;
        int innerSize = mapInput.parentWidth;

        if (verticalFirst == true) {
            // quét theo cột trước, nên đổi vai trò hai chiều
            outerSize = mapInput.parentWidth;
            innerSize = mapInput.parentHeight;
        }

        // ## 5 - duyệt từng ô trong parent
        for (int outerIndex = 0; outerIndex < outerSize; outerIndex++) {
            for (int innerIndex = 0; innerIndex < innerSize; innerIndex++) {

                // mặc định: duyệt theo hàng, rồi theo cột
                int localRow = outerIndex;
                int localColumn = innerIndex;

                if (verticalFirst == true) {
                    // đổi lại: duyệt theo cột, rồi theo hàng
                    localRow = innerIndex;
                    localColumn = outerIndex;
                }

                // ## 5.1 - chuyển sang tọa độ của toàn map
                int currentRow = parentStartRow + localRow;
                int currentColumn = parentStartColumn + localColumn;

                // ## 5.2 - bỏ qua ô đã được gom
                if (usedCells[localRow][localColumn] == true) {
                    continue;
                }

                // ## 5.3 - lấy tag của ô hiện tại
                char currentTag = mapInput.mapRows[currentRow].charAt(currentColumn);

                /*
                 * plan bước 6:
                 * Chọn một ô chưa được sử dụng.
                 * Tạm mở một rectangle kích thước 1×1.
                 * Nếu Plan A, kéo sang phải.
                 * Nếu Plan B, kéo xuống dưới.
                 * Gặp ô khác nhãn, ô đã dùng hoặc hết parent thì dừng.
                 */

                // ## 6 - mở rectangle mới, ban đầu chỉ có 1 ô
                int rectangleWidth = 1;
                int rectangleHeight = 1;

                // ## 6.1 - nếu planA ngang, thử kéo rectangle sang phải
                if (verticalFirst == false) {

                    while (localColumn + rectangleWidth < mapInput.parentWidth) {

                        int nextLocalColumn = localColumn + rectangleWidth;
                        int nextMapColumn = parentStartColumn + nextLocalColumn;

                        // gặp ô đã dùng hoặc khác tag thì dừng
                        if (usedCells[localRow][nextLocalColumn] == true
                                || mapInput.mapRows[currentRow].charAt(nextMapColumn) != currentTag) {
                            break;
                        }

                        // hợp lệ thì tăng chiều rộng thêm 1
                        rectangleWidth++;
                    }

                }

                // ## 7A - - sau khi kéo ngang, thử kéo rectangle xuống dưới
                if (verticalFirst == false) {

                    while (localRow + rectangleHeight < mapInput.parentHeight) {

                        int nextLocalRow = localRow + rectangleHeight;
                        int nextMapRow = parentStartRow + nextLocalRow;

                        // mặc định cho rằng cả hàng bên dưới đều hợp lệ
                        boolean canExtend = true;

                        // ## 7.1 - kiểm tra TẤT CẢ ô nằm ngay bên dưới rectangle
                        for (int columnOffset = 0; columnOffset < rectangleWidth; columnOffset++) {

                            int checkLocalColumn = localColumn + columnOffset;
                            int checkMapColumn = parentStartColumn + checkLocalColumn;

                            if (usedCells[nextLocalRow][checkLocalColumn] == true
                                    || mapInput.mapRows[nextMapRow].charAt(checkMapColumn) != currentTag) {

                                canExtend = false;
                                break;
                            }
                        }

                        // chỉ cần 1 ô không hợp lệ là không thể kéo cả hàng
                        if (canExtend == false) {
                            break;
                        }

                        rectangleHeight++;
                    }
                }

                else {
                    // ## 6.2 - nếu plabB scan dọc, thử kéo rectangle xuống dưới

                    while (localRow + rectangleHeight < mapInput.parentHeight) {

                        int nextLocalRow = localRow + rectangleHeight;
                        int nextMapRow = parentStartRow + nextLocalRow;

                        // gặp ô đã dùng hoặc khác tag thì dừng
                        if (usedCells[nextLocalRow][localColumn] == true
                                || mapInput.mapRows[nextMapRow].charAt(currentColumn) != currentTag) {
                            break;
                        }

                        // hợp lệ thì tăng chiều cao thêm 1
                        rectangleHeight++;
                        // ## 7B- sau khi kéo dọc, thử kéo rectangle sang phải
                        while (localColumn + rectangleWidth < mapInput.parentWidth) {

                            int nextLocalColumn = localColumn + rectangleWidth;
                            int nextMapColumn = parentStartColumn + nextLocalColumn;

                            // mặc định cho rằng cả cột bên phải đều hợp lệ
                            boolean canExtend = true;

                            // ## 7.1B - kiểm tra TẤT CẢ ô nằm ngay bên phải rectangle
                            for (int rowOffset = 0; rowOffset < rectangleHeight; rowOffset++) {

                                int checkLocalRow = localRow + rowOffset;
                                int checkMapRow = parentStartRow + checkLocalRow;

                                if (usedCells[checkLocalRow][nextLocalColumn] == true
                                        || mapInput.mapRows[checkMapRow].charAt(nextMapColumn) != currentTag) {

                                    canExtend = false;
                                    break;
                                }
                            }

                            // chỉ cần 1 ô không hợp lệ là không thể kéo cả cột
                            if (canExtend == false) {
                                break;
                            }

                            // hợp lệ thì tăng chiều rộng thêm 1
                            rectangleWidth++;
                        }
                    }
                }

                // ## 8 - đánh dấu toàn bộ ô trong rectangle đã SCAN thành true
                for (int rowOffset = 0; rowOffset < rectangleHeight; rowOffset++) {
                    for (int columnOffset = 0; columnOffset < rectangleWidth; columnOffset++) {

                        usedCells[localRow + rowOffset][localColumn + columnOffset] = true;

                    }
                }
                // ## 9 - tạo và lưu rectangle
                String rectangleLabelName = mapInput.labelNameByTag.get(currentTag);

                Rectangle currentRectangle = new Rectangle(
                        currentColumn,
                        currentRow,
                        rectangleWidth,
                        rectangleHeight,
                        rectangleLabelName);

                rectangles.add(currentRectangle);
            }

        }
        // 10 out loop gom và chọn kết quả từ 2 flow chọn rec, return result
        return rectangles;
    }

}
