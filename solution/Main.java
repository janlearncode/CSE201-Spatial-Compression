public class Main {
    public static void main(String[] args) {

    }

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
        return null; // Tạm thời, chưa triển khai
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
