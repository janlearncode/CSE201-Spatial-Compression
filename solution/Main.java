import java.util.Scanner;

public class Main {
    static Scanner sc = new Scanner(System.in);
    static StringBuilder sb = new StringBuilder();

    public static void main(String[] args) {

    }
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

    // Step 1: tạo 1 class object chứa info của input vào, gọi nó là MapData
    static class MapData {
        int mapWidth;
        int mapHeight;
        int parentWidth;
        int parentHeight;

        String[] mapRows;
        // thêm labelNameByTag vô đây
    }

    // Step 1.2: tạo 1 cái hàm đọc input đế nhét nd input store vào mapData
    static MapData readMapInput() throws Exception {
        // TODO: Đọc input
        String firstLine = sc.nextLine();
        // lấy số dấu phẩy là số phần tử (length) của mảng chứa thông tin về map
        String[] mapDimensions = firstLine.split(",");
        // store từng giá trị khi nhập
        int mapWidth = Integer.parseInt(mapDimensions[0]);
        int mapHeight = Integer.parseInt(mapDimensions[1]);

        int parentWidth = Integer.parseInt(mapDimensions[3]);
        int parentHeight = Integer.parseInt(mapDimensions[4]);

        // nhét cái thông số vừa rút được từ mảng store vào mapData
        MapData mapInput = new MapData(mapWidth, mapHeight, parentWidth, parentHeight);

        return mapInput; // Tạm thời, chưa triển khai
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
    static void compressMap(MapData originalMap) {
        // TODO: Thuật toán nén
        // Mỗi khi có một rectangle hoàn chỉnh:
        // gọi writeRectangle(...)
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

        // TODO: In đúng định dạng đề yêu cầu
    }

}
