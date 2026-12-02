import java.util.ArrayList;
import java.util.Arrays;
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

    public static void main(String[] args) throws Exception {
        // Step 1.3 - gọi readMapInput() để check dữ liệu đã store
        // ## 1 - lấy object MapData sau khi đọc toàn bộ input
        MapData mapInput = readMapInput();

        // ## 2 - test các giá trị đã lưu
        System.err.println("Map: " + mapInput.mapWidth + "x" + mapInput.mapHeight);
        System.err.println("Labels: " + Arrays.toString(mapInput.labelNamesById));
        System.err.println("Number of labels: " + mapInput.numberOfLabels);
        System.err.println("Cell IDs: " + Arrays.toString(mapInput.mapCellLabelbyIDs));

        // Step 2.3 - test thử RecStoreByInt và writeRectangles
        // ## 1 - tạo object lưu rectangle, ban đầu chứa tối đa 5 số int
        RecStoreByInt testRectangles = new RecStoreByInt(5);

        // ## 2 - tự đưa 2 rectangle vào để test output
        // mỗi rectangle gồm x, y, width, height, labelId
        // với input mẫu: ID 0 = sea, ID 1 = land
        testRectangles.addRect(0, 0, 2, 1, 1);
        testRectangles.addRect(2, 0, 1, 1, 0);

        // ## 3 - check số int đã store, 2 rectangle phải có 10 số
        System.err.println("Stored int values: " + testRectangles.size);

        // ## 4 - gọi hàm xuất các rectangle ra đúng format
        writeRectangles(mapInput, testRectangles);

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

        position = Math.min(inputLength, lineEnd + 1);

        // ## 4 - lấy 4 thông số kích thước từ mảng vừa tách - giờ đã ở dạng String
        int mapWidth = Integer.parseInt(mapDimensions[0].trim());
        int mapHeight = Integer.parseInt(mapDimensions[1].trim());

        int parentWidth = Integer.parseInt(mapDimensions[3].trim());
        int parentHeight = Integer.parseInt(mapDimensions[4].trim());

        // ## 5 - tạo object MapData và nhét 4 kích thước vào constructor
        MapData mapInput = new MapData(
                mapWidth, mapHeight, parentWidth, parentHeight);

        // FLOW 2: XONG "4,4,1,4,4,1" ĐỌC DÒNG KẾ TIẾP:
        /*
         * A,sea
         * B,land
         */

        // ## 6 - tạo bảng tra tag -> ID và danh sách tên label
        mapInput.labelConvertToIDs = new int[256];

        // -1 nghĩa là tag chưa có ID
        Arrays.fill(mapInput.labelConvertToIDs, -1);

        // tra tên label xem đã được gán ID chưa
        HashMap<String, Integer> nameToLabel = new HashMap<>();

        // lưu tên các label theo thứ tự ID: 0, 1, 2...
        ArrayList<String> names = new ArrayList<>();

        // ## 7 - đọc từng dòng khai báo label cho đến khi gặp dòng trống
        while (position < inputLength) {

            // tìm điểm kết thúc của dòng hiện tại
            lineEnd = position;

            while (lineEnd < inputLength && inputBytes[lineEnd] != '\n') {
                lineEnd++;
            }

            // chuyển riêng dòng hiện tại từ byte thành String
            String currentLine = new String(
                    inputBytes,
                    position,
                    lineEnd - position,
                    StandardCharsets.UTF_8).trim();

            // gặp dòng trống thì kết thúc phần khai báo label
            if (currentLine.isEmpty()) {
                position = Math.min(inputLength, lineEnd + 1);
                break;
            }

            // tìm dấu phẩy để tách tag và tên label
            int comma = currentLine.indexOf(',');

            // nếu không có dấu phẩy, đây có thể đã là dòng map
            if (comma < 0) {
                break;
            }

            // ## 7.1 - tách tag và tên label
            String currentTag = currentLine.substring(0, comma).trim();
            String labelName = currentLine.substring(comma + 1).trim();

            // ## 7.2 - xem tên label đã có ID chưa
            Integer labelId = nameToLabel.get(labelName);

            // names là ArrayList<String> ở trên, mỗi labelName được lưu thành 1 phần tử
            // ví dụ "sea" có 3 ký tự nhưng chỉ chiếm 1 phần tử trong names
            //
            // ban đầu names rỗng, size() = 0
            // khi gặp sea lần đầu, HashMap chưa có ID của nó
            // nên lấy size() hiện tại = 0 để gán ID, sau đó thêm sea vào names
            //
            // lúc này names = [sea], size() = 1
            // nếu gặp land thì ID mới = 1, thêm land vào names => size() = 2
            //
            // trường hợp tag khác cũng có labelName là sea:
            // HashMap đã lưu sea với ID 0 nên lấy lại ID này, không thêm trùng
            //
            // do ID được gán trước khi add, size() hiện tại cũng là index
            // mà label mới sẽ nằm ở sau khi được thêm vào ArrayList

            if (labelId == null) {
                // tên mới thì gán ID bằng số tên đã lưu
                labelId = names.size();
                names.add(labelName);
                nameToLabel.put(labelName, labelId);
            }

            // ## 7.3 - lưu ID theo ký tự tag
            if (!currentTag.isEmpty()) {
                int tagIndex = currentTag.charAt(0) & 0xFF;
                mapInput.labelConvertToIDs[tagIndex] = labelId;
            }

            // chuyển vị trí đọc sang dòng tiếp theo
            position = Math.min(inputLength, lineEnd + 1);
        }

        // FLOW 3: đã có bảng tra,
        /*
         * Nên giờ không cần chuyển từng dòng bản đồ sang String nữa.
         * VD: Đọc byte B = 66, tra bảng ra ID 1 rồi nhét vào mapCellLabelbyIDs
         */

        // ## 8 - đọc các ô trên map, chuyển tag thành ID để store
        // ví dụ: BBAB -> [1, 1, 0, 1], không cần giữ String "BBAB" nữa

        // ## 8.1 - tính số ô của toàn bộ map
        long totalCells = (long) mapWidth * mapHeight;

        // vì mảng Java dùng int làm index, quá lớn thì không cấp phát được
        if (totalCells > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Map qua lon");
        }

        // tạo mảng byte để store ID của từng ô
        mapInput.mapCellLabelbyIDs = new byte[(int) totalCells];

        int storedCells = 0;

        // ## 8.2 - duyệt input từ vị trí hàng map đầu tiên
        while (position < inputLength && storedCells < totalCells) {

            // đọc 1 byte hiện tại, rồi dời position sang byte kế tiếp
            int currentTag = inputBytes[position] & 0xFF;
            position++;

            // bỏ qua khoảng trắng, xuống dòng... vì không phải ô map
            if (currentTag <= ' ') {
                continue;
            }

            // ## 8.3 - dùng mã byte của tag để tra ID nhãn
            // vd B = 66, labelConvertToIDs[66] = 1
            int labelId = mapInput.labelConvertToIDs[currentTag];

            // Claude có xử lý luôn trường hợp gặp tag chưa khai báo
            if (labelId < 0) {

                // lấy chính ký tự tag làm tên label dự phòng
                String fallbackName = String.valueOf((char) currentTag);

                Integer existingId = nameToLabel.get(fallbackName);

                if (existingId == null) {
                    existingId = names.size();
                    names.add(fallbackName);
                    nameToLabel.put(fallbackName, existingId);
                }

                labelId = existingId;
                mapInput.labelConvertToIDs[currentTag] = labelId;
            }

            // ## 8.4 - store ID thay vì ký tự gốc
            mapInput.mapCellLabelbyIDs[storedCells] = (byte) labelId;
            storedCells++;
        }

        // ## 9 - kiểm tra xem đã đọc đủ số ô chưa
        if (storedCells < totalCells) {
            throw new IllegalArgumentException(
                    "Thieu o: " + storedCells + "/" + totalCells);
        }

        // byte của bản Claude chỉ cho phép tối đa 127 ID nhãn
        if (names.size() > 127) {
            throw new IllegalArgumentException("Qua 127 labels");
        }

        // ## 10 - lưu bảng tên và tổng số nhãn vào MapData
        mapInput.labelNamesById = names.toArray(new String[0]);
        mapInput.numberOfLabels = names.size();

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
                    buffer, usedLength, buffer.length - usedLength); // input.read() thuộc InputStream, đọc dữ liệu vào
                                                                     // buffer
            // VD: đọc được "4,4" thì buffer chứa [52, 44, 52]
            // bytesRead = 3 vì đã đọc 3 byte, KHÔNG phải giá trị của byte
            // usedLength cộng thêm số byte vừa đọc để biết vị trí ghi tiếp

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

    // Step 2: tạo class lưu các rectangle bằng int[] thay vì từng object Rectangle
    static class RecStoreByInt {
        /*
         * Trong V1, mỗi rectangle là một object có năm field.
         * Ở V2, các rectangle được lưu liên tiếp trong một mảng int[],
         * cứ năm số là một rectangle:
         * 
         */

        int[] data;
        int size; // số phần tử int đã store, không phải số rectangle

        // constructor: tạo mảng với sức chứa ban đầu
        RecStoreByInt(int capacity) {
            data = new int[Math.max(5, capacity)];
        }

        // ## 1 - mở rộng mảng khi không đủ chỗ chứa dữ liệu mới
        void grow() {
            int[] biggerData = new int[data.length * 2];
            System.arraycopy(data, 0, biggerData, 0, size);
            data = biggerData;
        }

        // ## 2 - thêm một số nguyên, dùng cho các cấu trúc trung gian của thuật toán
        void add(int value) {
            if (size == data.length) {
                grow();
            }

            data[size] = value;
            size++;
        }

        // ## 3 - lưu một rectangle bằng 5 giá trị int liên tiếp
        void addRect(int x, int y, int width, int height, int labelId) {

            // nếu thiếu chỗ chứa 5 giá trị thì mở rộng mảng
            while (size + 5 > data.length) {
                grow();
            }

            data[size] = x;
            data[size + 1] = y;
            data[size + 2] = width;
            data[size + 3] = height;
            data[size + 4] = labelId;

            size += 5;
        }
    }

    // Step 2.1 - chuyển một số nguyên thành các byte ký tự để chuẩn bị in output
    // SUPPORT CHO writeRec
    static int putInt(byte[] buffer, int position, int number) {

        // ## 1 - trường hợp number = 0 thì store ký tự '0'
        if (number == 0) {
            buffer[position] = '0';
            return position + 1;
        }

        // ## 2 - lấy từng chữ số của number rồi store vào buffer
        int start = position;

        while (number > 0) {

            int digit = number % 10;

            // VD digit = 3 => '0' + 3 = mã byte của ký tự '3'
            buffer[position] = (byte) ('0' + digit);

            position++;
            number /= 10;
        }

        // ## 3 - do lấy chữ số từ cuối lên nên cần đảo lại thứ tự
        int left = start;
        int right = position - 1;

        while (left < right) {
            byte temp = buffer[left];
            buffer[left] = buffer[right];
            buffer[right] = temp;

            left++;
            right--;
        }

        // trả về vị trí trống tiếp theo trong buffer
        return position;
    }

    // Step 2.2 - lấy các rectangle đã store và xuất theo format của đề
    // ROLE NHƯ writeRec ở V1
    static void writeRectangles(MapData mapInput, RecStoreByInt rectangles) {

        // ## 1 - chuyển tên các label từ String sang byte để chuẩn bị in
        byte[][] labelNamesAsBytes = new byte[mapInput.numberOfLabels][];

        for (int labelId = 0; labelId < mapInput.numberOfLabels; labelId++) {
            labelNamesAsBytes[labelId] = mapInput.labelNamesById[labelId].getBytes(StandardCharsets.UTF_8);
        }

        // ## 2 - tạo buffer để gom output trước khi ghi ra
        byte[] outputBuffer = new byte[1 << 16];
        int outputPosition = 0;

        // ## 3 - đọc từng rectangle, cứ 5 phần tử int là 1 rectangle
        for (int index = 0; index < rectangles.size; index += 5) {

            // phần tử thứ 5 là ID của label
            int labelId = rectangles.data[index + 4];

            // từ ID tra ra tên label đã được chuyển thành byte
            byte[] currentLabelName = labelNamesAsBytes[labelId];

            // ## 3.1 - kiểm tra buffer có đủ chỗ chứa rectangle tiếp theo không
            if (outputPosition + 64 + currentLabelName.length > outputBuffer.length) {

                // buffer gần đầy thì ghi dữ liệu hiện tại ra trước
                System.out.write(outputBuffer, 0, outputPosition);
                outputPosition = 0;

                // nếu tên label quá dài thì tạo buffer lớn hơn
                if (64 + currentLabelName.length > outputBuffer.length) {
                    outputBuffer = new byte[64 + currentLabelName.length];
                }
            }

            // ## 3.2 - ghi 4 thông số đầu, ngăn cách bằng dấu phẩy
            outputPosition = putInt(outputBuffer, outputPosition, rectangles.data[index]);
            outputBuffer[outputPosition++] = ',';

            outputPosition = putInt(outputBuffer, outputPosition, rectangles.data[index + 1]);
            outputBuffer[outputPosition++] = ',';

            outputPosition = putInt(outputBuffer, outputPosition, rectangles.data[index + 2]);
            outputBuffer[outputPosition++] = ',';

            outputPosition = putInt(outputBuffer, outputPosition, rectangles.data[index + 3]);
            outputBuffer[outputPosition++] = ',';

            // ## 3.3 - thêm tên label vào sau dấu phẩy cuối cùng
            System.arraycopy(
                    currentLabelName, 0,
                    outputBuffer, outputPosition,
                    currentLabelName.length);

            outputPosition += currentLabelName.length;

            // kết thúc một rectangle bằng ký tự xuống dòng
            outputBuffer[outputPosition++] = '\n';
        }

        // ## 4 - ghi nốt phần dữ liệu còn lại trong buffer
        System.out.write(outputBuffer, 0, outputPosition);
        System.out.flush();
    }

    // Step 3 - thuật toán nén chính của V2
    static RecStoreByInt compressProVjp(MapData mapInput) {

        // ## 1 - lấy thông số từ MapData để xử lý
        int mapWidth = mapInput.mapWidth;
        int mapHeight = mapInput.mapHeight;
        int parentWidth = mapInput.parentWidth;
        int parentHeight = mapInput.parentHeight;

        byte[] cellIDs = mapInput.mapCellLabelbyIDs;

        // số điểm lưới trên một hàng = số ô ngang + 1
        int pointsPerRow = mapWidth + 1;

        // ## 2 - tạo mảng đánh dấu các cạnh nằm ngang
        // cạnh ngang nằm giữa ô ở hàng trên và ô ở hàng dưới
        boolean[] hOpen = new boolean[(mapHeight + 1) * mapWidth];

        for (int y = 1; y < mapHeight; y++) {

            // gặp ranh giới giữa 2 parent thì không mở cạnh
            if (y % parentHeight == 0) {
                continue;
            }

            int upperRowStart = (y - 1) * mapWidth;
            int lowerRowStart = y * mapWidth;

            for (int x = 0; x < mapWidth; x++) {

                // nếu hai ô trên dưới cùng ID thì cạnh giữa chúng mở
                hOpen[y * mapWidth + x] = cellIDs[upperRowStart + x] == cellIDs[lowerRowStart + x];
            }
        }

        // ## 3 - tạo mảng đánh dấu các cạnh nằm dọc
        // cạnh dọc nằm giữa ô bên trái và ô bên phải
        boolean[] vOpen = new boolean[mapHeight * pointsPerRow];

        for (int y = 0; y < mapHeight; y++) {

            int rowStart = y * mapWidth;

            for (int x = 1; x < mapWidth; x++) {

                // gặp ranh giới giữa 2 parent thì không mở cạnh
                if (x % parentWidth == 0) {
                    continue;
                }

                // nếu hai ô trái phải cùng ID thì cạnh giữa chúng mở
                vOpen[y * pointsPerRow + x] = cellIDs[rowStart + x - 1] == cellIDs[rowStart + x];
            }
        }

        // TODO: các bước tiếp theo của compressProVjp()
        // tạm return null để file vẫn biên dịch được
        // chưa được gọi hàm này trong main()
        return null;
    }

}
