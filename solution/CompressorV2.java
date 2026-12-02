import java.util.HashMap;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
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

public class CompressorV2 {
    // vì V2 đọc input thẳng bằng = byte, không dùng Scanner

    public static void main(String[] args) {

    }

    // Step 1: tạo 1 class object chứa info của input vào, gọi nó là MapData
    static class MapData {
        // 4 field giống V1
        int mapWidth;
        int mapHeight;
        int parentWidth;
        int parentHeight;

        // field mới bên V2:
        byte[] mapCellLabelbyIDs; // ID nhãn của toàn bộ ô
        int[] labelConvertToIDs; // Từ ký tự tag tra ra ID
        String[] labelNamesById; // Từ ID tra ra tên như sea
        int numberOfLabels; // Số tên nhãn khác nhau

        // constructor
        public MapData(int mapWidth, int mapHeight, int parentWidth, int parentHeight) {

            this.mapWidth = mapWidth;
            this.mapHeight = mapHeight;
            this.parentWidth = parentWidth;
            this.parentHeight = parentHeight;
        }

    }

    // Step 1.2: cho method input đế nhét nd input store vào mapData
    static MapData readMapInput() throws Exception {

        // FLOW: một hàm đọc toàn bộ System.in thành byte[], sau đó một hàm phân tích
        // mảng byte này

        // ## 1 - đọc toàn bộ input vào mảng byte
        byte[] inputBytes = readAllInputBytes(System.in);

        int inputLength = inputBytes.length;
        int position = 0;

        // ## 2 - tìm vị trí kết thúc dòng đầu tiên (header)
        int lineEnd = position;

        while (lineEnd < inputLength && inputBytes[lineEnd] != '\n') {
            lineEnd++;
        }

        // ## 3 - chỉ chuyển phần header thành String để tách thông số
        String firstLine = new String(
                inputBytes,
                position,
                lineEnd - position,
                StandardCharsets.UTF_8).trim();

        String[] mapDimensions = firstLine.split(",");

        // chuyển vị trí đọc sang dòng kế tiếp
        position = Math.min(inputLength, lineEnd + 1);

        // ## 1.2 - lấy 4 thông số kích thước từ mảng vừa tách
        int mapWidth = Integer.parseInt(mapDimensions[0].trim());
        int mapHeight = Integer.parseInt(mapDimensions[1].trim());

        int parentWidth = Integer.parseInt(mapDimensions[3].trim());
        int parentHeight = Integer.parseInt(mapDimensions[4].trim());

        // ## 1.3 - tạo object MapData và nhét 4 kích thước vào constructor
        MapData mapInput = new MapData(
                mapWidth, mapHeight, parentWidth, parentHeight);

        return mapInput;
    }

    // METHOD READ INPUT = BYTE, support cho readMapinput
    static byte[] readAllInputBytes(InputStream input) throws IOException {

        // ## 1 - tạo mảng chứa byte ban đầu
        byte[] buffer = new byte[1 << 16];
        // new byte[1 << 16] nghĩa là tạo vùng chứa ban đầu 65.536 byte.
        // Nếu input lớn hơn, hàm tự mở rộng mảng.

        // vì: vd 4,4,1,4,4,1
        /*
         * Khi đó:
         * - buffer[0] = 52 tức '4'
         * - buffer[1] = 44 tức ','
         * - buffer[2] = 52 tức '4'
         */
        int usedLength = 0;

        // ## 2 - đọc input cho đến khi hết dữ liệu
        while (true) {

            // buffer đầy thì tạo mảng mới lớn gấp đôi
            if (usedLength == buffer.length) {
                byte[] biggerBuffer = new byte[buffer.length * 2];

                System.arraycopy(buffer, 0, biggerBuffer, 0, usedLength);
                buffer = biggerBuffer;
            }

            // đọc tiếp vào những vị trí còn trống
            int bytesRead = input.read(
                    buffer, usedLength, buffer.length - usedLength); // input.read là của InputStream
                    // chưa đi hết cuối input, nó sẽ đưa value của từng tp trong input ra
                    // như này: 4 => 52 => byteRead này = 52 -> update usedLength

            // -1 nghĩa là đã đọc đến cuối input
            if (bytesRead == -1) {
                break;
            }

            usedLength += bytesRead; // update usedlength
        }

        // ## 3 - trả mảng có kích thước bằng đúng số byte đã đọc
        if (usedLength == buffer.length) {
            return buffer;
        }

        byte[] result = new byte[usedLength];
        System.arraycopy(buffer, 0, result, 0, usedLength);

        return result;
    }
    // convert

}
