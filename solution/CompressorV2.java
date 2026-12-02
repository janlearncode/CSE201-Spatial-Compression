import java.util.HashMap;
import java.util.Scanner;

public class CompressorV2 {
    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {

    }

    // Step 1: tạo 1 class object chứa info của input vào, gọi nó là MapData
    static class MapData {
        // 4 field giống V1
        int mapWidth;
        int mapHeight;
        int parentWidth;
        int parentHeight;

        String[] mapRows;

        // constructor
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

    // Step 1.2: cho method input đế nhét nd input store vào mapData
    static MapData readMapInput() throws Exception {

        // ## 1 - đọc các thông số của map trước, và parent
        String firstLine = sc.nextLine();

        // lấy số dấu phẩy là số phần tử (length) của mảng chứa thông tin về map
        String[] mapDimensions = firstLine.split(",");

        return mapInput;
    }

}
