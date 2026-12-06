import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;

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

/*
 * MainV2 - nén bản đồ thành các rectangle không chồng lấn.
 * Dựa trên thuật toán OptimalPartitioner của Claude, giữ các tên đã chốt cho V2.
 * Input:  header, bảng tag/label, dòng trống, các hàng bản đồ.
 * Output: x,y,width,height,label (mỗi rectangle một dòng).
 */

public class Main {

    // vì V2 đọc input thẳng bằng = byte, không dùng Scanner

    // Dành một phần thời gian cho matching để còn đủ thời gian tạo output.
    // Giảm từ 2500 xuống 600 ms: trên bản đồ rải lỗ ngẫu nhiên, giai đoạn Pothen-Fan
    // chạy hàng trăm vòng (tới ~2,7 s) nhưng chỉ bớt thêm ~0,01% số rectangle.
    // Hết ngân sách vẫn xuất output hợp lệ (đã kiểm tra), chỉ có thể nhiều hơn vài rectangle.
    static final long MATCHING_BUDGET_MS = 600;
    static long deadline = Long.MAX_VALUE;
    static boolean hitDeadline;

    // Thống kê cho lúc kiểm tra thuật toán, không in khi nộp bài.
    static int lastReflex, lastHChords, lastVChords, lastEdges;
    static int lastMatching, lastChosen, lastPhases;

    public static void main(String[] args) throws Exception {
        long startTime = System.nanoTime();
        deadline = startTime + MATCHING_BUDGET_MS * 1_000_000L;

        // Step 1.3 - gọi readMapInput() để check dữ liệu đã store
        // ## 1 - lấy object MapData sau khi đọc toàn bộ input
        // Step 1 - đọc input, chuyển tag của mỗi ô sang ID nhãn dạng byte
        MapData mapInput = readMapInput();

        // Step 3 - nén map, kết quả là các nhóm 5 số int cho mỗi rectangle
        RecStoreByInt rectangles = compressProVjp(mapInput);

        // Step 2.2 - từ ID nhãn tra tên và xuất đúng format
        writeRectangles(mapInput, rectangles);
    }


    // === GHI CHÚ TEST CŨ CỦA MAIN (giữ lại, không chạy lúc nộp) ===
    // Step 1.3 - gọi readMapInput() để check dữ liệu đã store
    // ## 1 - lấy object MapData sau khi đọc toàn bộ input
    // ## 2 - test các giá trị đã lưu
    // System.err.println("Map: " + mapInput.mapWidth + "x" + mapInput.mapHeight);
    // System.err.println("Labels: " + Arrays.toString(mapInput.labelNamesById));
    // System.err.println("Number of labels: " + mapInput.numberOfLabels);
    // System.err.println("Cell IDs: " + Arrays.toString(mapInput.mapCellLabelbyIDs));
    // Step 2.3 - test thử RecStoreByInt và writeRectangles
    // ## 1 - tạo object lưu rectangle, ban đầu chứa tối đa 5 số int
    // RecStoreByInt testRectangles = new RecStoreByInt(5);
    // ## 2 - tự đưa 2 rectangle vào để test output
    // mỗi rectangle gồm x, y, width, height, labelId
    // với input mẫu: ID 0 = sea, ID 1 = land
    // testRectangles.addRect(0, 0, 2, 1, 1);
    // testRectangles.addRect(2, 0, 1, 1, 0);
    // ## 3 - check số int đã store, 2 rectangle phải có 10 số
    // System.err.println("Stored int values: " + testRectangles.size);
    // ## 4 - gọi hàm xuất các rectangle ra đúng format
    // writeRectangles(mapInput, testRectangles);

    // Step 1: tạo 1 class object chứa info của input vào, gọi nó là MapData
    // Step 1 - object lưu thông tin map sau khi đọc input
    static class MapData {
        // 4 field giống V1
        int mapWidth;
        int mapHeight;
        int parentWidth;
        int parentHeight;

        // field mới bên V2:
        byte[] mapCellLabelbyIDs; // ID nhãn của toàn bộ ô
        // từng tag A/B... được đổi thành ID 0/1... để store
        int[] labelConvertToIDs; // Từ ký tự tag tra ra ID
        // từ mã byte của tag tra ra ID nhãn
        String[] labelNamesById; // Từ ID tra ra tên như sea
        // từ ID nhãn tra ngược ra tên (sea, land...)
        int numberOfLabels; // Số tên nhãn khác nhau

        // constructor
        MapData(int mapWidth, int mapHeight, int parentWidth, int parentHeight) {
            this.mapWidth = mapWidth;
            this.mapHeight = mapHeight;
            this.parentWidth = parentWidth;
            this.parentHeight = parentHeight;
        }
    }

    // Step 1.2: cho method input đế nhét nd input store vào mapData
    // Step 1.2 - đọc input dưới dạng byte, rồi phân tích từng phần
    static MapData readMapInput() throws Exception {
        // FLOW: một hàm đọc toàn bộ System.in thành byte[], sau đó một hàm phân tích
        // mảng byte này
        // ## 1 - đọc toàn bộ input vào mảng byte
        byte[] inputBytes = readAllInputBytes(System.in);
        int inputLength = inputBytes.length;
        int position = 0;

        // ## 1 - đọc dòng header và chuyển riêng phần đó sang String
        // ## 2 - tìm vị trí kết thúc dòng đầu tiên (header)
        int lineEnd = position;
        while (lineEnd < inputLength && inputBytes[lineEnd] != '\n') {
            lineEnd++;
        }
        // ## 3 - chỉ chuyển phần header thành String để tách thông số
        String firstLine = new String(
                inputBytes, position, lineEnd - position, StandardCharsets.UTF_8).trim();
        String[] mapDimensions = firstLine.split(",");
        if (mapDimensions.length < 6) {
            throw new IllegalArgumentException("Thieu thong so header");
        }
        position = Math.min(inputLength, lineEnd + 1);

        // ## 4 - lấy 4 thông số kích thước từ mảng vừa tách - giờ đã ở dạng String
        int mapWidth = Integer.parseInt(mapDimensions[0].trim());
        int mapHeight = Integer.parseInt(mapDimensions[1].trim());
        int parentWidth = Integer.parseInt(mapDimensions[3].trim());
        int parentHeight = Integer.parseInt(mapDimensions[4].trim());
        if (mapWidth <= 0 || mapHeight <= 0 || parentWidth <= 0 || parentHeight <= 0) {
            throw new IllegalArgumentException("Kich thuoc khong hop le");
        }
        // ## 5 - tạo object MapData và nhét 4 kích thước vào constructor
        MapData mapInput = new MapData(mapWidth, mapHeight, parentWidth, parentHeight);

        // ## 2 - tạo bảng tra tag -> ID và danh sách tên nhãn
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
        // ## 3 - đọc các dòng A,sea; B,land... cho đến dòng trống
        while (position < inputLength) {
            // tìm điểm kết thúc của dòng hiện tại
            lineEnd = position;
            while (lineEnd < inputLength && inputBytes[lineEnd] != '\n') {
                lineEnd++;
            }
            // chuyển riêng dòng hiện tại từ byte thành String
            String currentLine = new String(
                    inputBytes, position, lineEnd - position, StandardCharsets.UTF_8).trim();
            // gặp dòng trống thì kết thúc phần khai báo label
            if (currentLine.isEmpty()) {
                position = Math.min(inputLength, lineEnd + 1);
                break;
            }
            // tìm dấu phẩy để tách tag và tên label
            int comma = currentLine.indexOf(',');
            // nếu không có dấu phẩy, đây có thể đã là dòng map
            if (comma < 0) {
                break; // nếu không có dấu phẩy thì đã tới hàng map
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
            // size() là số tên nhãn đã lưu, không phải số ký tự trong tên.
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
        // ## 4 - đọc từng ô map trực tiếp từ byte, store ID thay vì ký tự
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
                continue; // bỏ qua xuống dòng và khoảng trắng
            }
            // ## 8.3 - dùng mã byte của tag để tra ID nhãn
            // vd B = 66, labelConvertToIDs[66] = 1
            int labelId = mapInput.labelConvertToIDs[currentTag];
            // Claude có xử lý luôn trường hợp gặp tag chưa khai báo
            if (labelId < 0) {
                // Tag chưa khai báo thì dùng chính ký tự đó làm tên nhãn.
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
            throw new IllegalArgumentException("Thieu o: " + storedCells + "/" + totalCells);
        }
        // Giữ giới hạn của parser Claude để các đoạn phía sau đọc byte ID nhất quán.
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
    // Đọc toàn bộ System.in thành byte[], tự tăng buffer nếu input lớn hơn 65.536 byte.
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
            // ## 3 - trả mảng có kích thước bằng đúng số byte đã đọc
        if (usedLength == buffer.length) {
                byte[] biggerBuffer = new byte[buffer.length * 2];
                System.arraycopy(buffer, 0, biggerBuffer, 0, usedLength);
                buffer = biggerBuffer;
            }
            // đọc tiếp vào những vị trí còn trống
            // input.read() thuộc InputStream, đọc dữ liệu vào buffer
            // VD: đọc được "4,4" thì buffer chứa [52, 44, 52]
            // bytesRead = 3 vì đã đọc 3 byte, KHÔNG phải giá trị của byte
            // usedLength cộng thêm số byte vừa đọc để biết vị trí ghi tiếp
            // -1 nghĩa là đã đọc đến cuối input
            // bytesRead đếm SỐ byte vừa đọc, không phải giá trị ký tự.
            int bytesRead = input.read(buffer, usedLength, buffer.length - usedLength);
            if (bytesRead == -1) {
                break; // EOF: đã đọc hết input
            }
            usedLength += bytesRead; // update usedlength
        }
        if (usedLength == buffer.length) {
            return buffer;
        }
        byte[] result = new byte[usedLength];
        System.arraycopy(buffer, 0, result, 0, usedLength);
        return result;
    }

    // Step 2: tạo class lưu các rectangle bằng int[] thay vì từng object Rectangle
    // Step 2 - thay object Rectangle của V1 bằng mảng int[] lưu 5 số/rectangle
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

        // Dùng cả để lưu bộ ba thông tin chord trong thuật toán.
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
    // Step 2.1 - chuyển số nguyên thành các byte ký tự để xuất output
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
        // Do lấy chữ số từ cuối lên, đảo lại thứ tự vừa store.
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
    // Step 2.2 - lấy 5 số mỗi rectangle và in x,y,width,height,label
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
            System.arraycopy(currentLabelName, 0, outputBuffer, outputPosition, currentLabelName.length);
            outputPosition += currentLabelName.length;
            // kết thúc một rectangle bằng ký tự xuống dòng
            outputBuffer[outputPosition++] = '\n';
        }
        // ## 4 - ghi nốt phần dữ liệu còn lại trong buffer
        System.out.write(outputBuffer, 0, outputPosition);
        System.out.flush();
    }

    // Step 3 - thuật toán nén chính của V2
    // Step 3 - thuật toán nén chính, trả về các rectangle đã store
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
        // ## 1 - xác định cạnh nằm ngang có mở không (giữa hai hàng ô)
        boolean[] hOpen = new boolean[(mapHeight + 1) * mapWidth];
        for (int y = 1; y < mapHeight; y++) {
            // gặp ranh giới giữa 2 parent thì không mở cạnh
            if (y % parentHeight == 0) {
                continue; // không nối qua ranh giới parent
            }
            int upperRowStart = (y - 1) * mapWidth;
            int lowerRowStart = y * mapWidth;
            for (int x = 0; x < mapWidth; x++) {
                // nếu hai ô trên dưới cùng ID thì cạnh giữa chúng mở
                hOpen[y * mapWidth + x] =
                        cellIDs[upperRowStart + x] == cellIDs[lowerRowStart + x];
            }
        }

        // ## 3 - tạo mảng đánh dấu các cạnh nằm dọc
        // cạnh dọc nằm giữa ô bên trái và ô bên phải
        // ## 2 - xác định cạnh nằm dọc có mở không (giữa hai cột ô)
        boolean[] vOpen = new boolean[mapHeight * pointsPerRow];
        for (int y = 0; y < mapHeight; y++) {
            int rowStart = y * mapWidth;
            for (int x = 1; x < mapWidth; x++) {
                // gặp ranh giới giữa 2 parent thì không mở cạnh
                if (x % parentWidth == 0) {
                    continue;
                }
                // nếu hai ô trái phải cùng ID thì cạnh giữa chúng mở
                vOpen[y * pointsPerRow + x] =
                        cellIDs[rowStart + x - 1] == cellIDs[rowStart + x];
            }
        }

        // Step 3.1 - phân loại các điểm giao của cạnh trước khi bắt đầu cắt
        // pflag store trạng thái từng điểm:
        // 1 = điểm lõm, 2 = cạnh ngang phải mở, 4 = cạnh dọc dưới mở
        // 8 = cả 4 cạnh mở, tức điểm nằm bên trong một vùng
        // ## 4 - phân loại các điểm giao của cạnh trước khi bắt đầu cắt
        // ## 3 - phân loại điểm giao trước khi cắt
        // 1 = reflex (điểm lõm), 2 = cạnh ngang bên phải mở,
        // 4 = cạnh dọc phía dưới mở, 8 = cả bốn cạnh mở.
        byte[] pflag = new byte[(mapHeight + 1) * pointsPerRow];
        int reflexCount = 0;
        // ## 4.1 - duyệt các điểm giao bên trong map
        for (int y = 1; y < mapHeight; y++) {
            int horizontalBase = y * mapWidth;
            int verticalUpperBase = (y - 1) * pointsPerRow;
            int verticalLowerBase = y * pointsPerRow;
            for (int x = 1; x < mapWidth; x++) {
                // lấy trạng thái 4 cạnh bao quanh điểm (x, y)
                boolean leftOpen = hOpen[horizontalBase + x - 1];
                boolean rightOpen = hOpen[horizontalBase + x];
                boolean aboveOpen = vOpen[verticalUpperBase + x];
                boolean belowOpen = vOpen[verticalLowerBase + x];
                // ## 4.2 - một cạnh ngang mở và một cạnh dọc mở
                // tức 3 ô cùng vùng tạo thành một điểm lõm
                if (leftOpen != rightOpen && aboveOpen != belowOpen) {
                    pflag[verticalLowerBase + x] = (byte)
                            (1 | (rightOpen ? 2 : 0) | (belowOpen ? 4 : 0));
                    reflexCount++;
                } else if (leftOpen && rightOpen && aboveOpen && belowOpen) {
                    // cả 4 cạnh mở, điểm nằm hoàn toàn bên trong vùng
                    pflag[verticalLowerBase + x] = 8;
                }
            }
        }
        lastReflex = reflexCount;

        // TODO: các bước tiếp theo của compressProVjp()
        // tạm return null để file vẫn biên dịch được
        // chưa được gọi hàm này trong main()
        // Ba comment trên là ghi chú khi V2 còn đang dựng, đã được hoàn thành bên dưới.
        // Hiện tại không return null nữa vì cần kết quả rectangle thật.
        // ## 4 - tìm chord ngang nối hai điểm lõm qua các điểm full
        // Mỗi chord ngang store ba số: y, x bắt đầu, x kết thúc.
        RecStoreByInt horizontalChords = new RecStoreByInt(64);
        for (int y = 1; y < mapHeight; y++) {
            int horizontalBase = y * mapWidth;
            int pointBase = y * pointsPerRow;
            int x = 0;
            while (x < mapWidth) {
                if (!hOpen[horizontalBase + x]) {
                    x++;
                    continue;
                }
                int startX = x;
                int endX = x + 1;
                while (endX < mapWidth && pflag[pointBase + endX] == 8) {
                    endX++;
                }
                if ((pflag[pointBase + startX] & 1) != 0
                        && (pflag[pointBase + endX] & 1) != 0) {
                    horizontalChords.add(y);
                    horizontalChords.add(startX);
                    horizontalChords.add(endX);
                }
                x = endX;
            }
        }

        // ## 5 - tìm chord dọc, mỗi chord store: x, y đầu, y cuối
        RecStoreByInt verticalChords = new RecStoreByInt(64);
        for (int x = 1; x < mapWidth; x++) {
            int y = 0;
            while (y < mapHeight) {
                if (!vOpen[y * pointsPerRow + x]) {
                    y++;
                    continue;
                }
                int startY = y;
                int endY = y + 1;
                while (endY < mapHeight && pflag[endY * pointsPerRow + x] == 8) {
                    endY++;
                }
                if ((pflag[startY * pointsPerRow + x] & 1) != 0
                        && (pflag[endY * pointsPerRow + x] & 1) != 0) {
                    verticalChords.add(x);
                    verticalChords.add(startY);
                    verticalChords.add(endY);
                }
                y = endY;
            }
        }

        int horizontalCount = horizontalChords.size / 3;
        int verticalCount = verticalChords.size / 3;
        boolean[] selectedHorizontal = new boolean[horizontalCount];
        boolean[] selectedVertical = new boolean[verticalCount];
        lastHChords = horizontalCount;
        lastVChords = verticalCount;
        lastEdges = 0;
        lastMatching = 0;

        // ## 6 - chọn những chord không cắt nhau.
        // Nếu chỉ có một hướng, lấy tất cả chord của hướng đó.
        if (horizontalCount == 0 || verticalCount == 0) {
            Arrays.fill(selectedHorizontal, true);
            Arrays.fill(selectedVertical, true);
        } else {
            // Đánh dấu chord dọc đi qua mỗi điểm lưới.
            int[] verticalChordAtPoint = new int[(mapHeight + 1) * pointsPerRow];
            Arrays.fill(verticalChordAtPoint, -1);
            for (int j = 0; j < verticalCount; j++) {
                int x = verticalChords.data[3 * j];
                int startY = verticalChords.data[3 * j + 1];
                int endY = verticalChords.data[3 * j + 2];
                for (int y = startY; y <= endY; y++) {
                    verticalChordAtPoint[y * pointsPerRow + x] = j;
                }
            }

            // ## 6.1 - dựng đồ thị giao nhau theo CSR.
            // off[i]..off[i+1] chỉ đoạn chứa danh sách chord dọc cắt chord ngang i.
            int[] off = new int[horizontalCount + 1];
            for (int i = 0; i < horizontalCount; i++) {
                int base = horizontalChords.data[3 * i] * pointsPerRow;
                int startX = horizontalChords.data[3 * i + 1];
                int endX = horizontalChords.data[3 * i + 2];
                int count = 0;
                for (int x = startX; x <= endX; x++) {
                    if (verticalChordAtPoint[base + x] >= 0) {
                        count++;
                    }
                }
                off[i + 1] = off[i] + count;
            }
            int edgeCount = off[horizontalCount];
            int[] adj = new int[edgeCount];
            for (int i = 0, k = 0; i < horizontalCount; i++) {
                int base = horizontalChords.data[3 * i] * pointsPerRow;
                int startX = horizontalChords.data[3 * i + 1];
                int endX = horizontalChords.data[3 * i + 2];
                for (int x = startX; x <= endX; x++) {
                    int verticalId = verticalChordAtPoint[base + x];
                    if (verticalId >= 0) {
                        adj[k++] = verticalId;
                    }
                }
            }
            verticalChordAtPoint = null;
            lastEdges = edgeCount;

            // ## 6.2 - matching + tập đỉnh độc lập cực đại.
            maxIndependentSet(horizontalCount, verticalCount, off, adj,
                    selectedHorizontal, selectedVertical);
        }

        // ## 7 - cắt theo các chord đã chọn bằng cách đóng cạnh.
        int chosen = 0;
        for (int i = 0; i < horizontalCount; i++) {
            if (!selectedHorizontal[i]) {
                continue;
            }
            chosen++;
            int base = horizontalChords.data[3 * i] * mapWidth;
            int startX = horizontalChords.data[3 * i + 1];
            int endX = horizontalChords.data[3 * i + 2];
            for (int x = startX; x < endX; x++) {
                hOpen[base + x] = false;
            }
        }
        for (int j = 0; j < verticalCount; j++) {
            if (!selectedVertical[j]) {
                continue;
            }
            chosen++;
            int x = verticalChords.data[3 * j];
            int startY = verticalChords.data[3 * j + 1];
            int endY = verticalChords.data[3 * j + 2];
            for (int y = startY; y < endY; y++) {
                vOpen[y * pointsPerRow + x] = false;
            }
        }
        lastChosen = chosen;

        // ## 8 - xử lý các điểm lõm còn lại bằng một đường cắt thẳng.
        for (int y = 1; y < mapHeight; y++) {
            for (int x = 1; x < mapWidth; x++) {
                int flag = pflag[y * pointsPerRow + x];
                if ((flag & 1) == 0) {
                    continue;
                }
                boolean rightOpen = (flag & 2) != 0;
                boolean belowOpen = (flag & 4) != 0;
                int horizontalEdge = rightOpen
                        ? y * mapWidth + x : y * mapWidth + x - 1;
                int verticalEdge = belowOpen
                        ? y * pointsPerRow + x : (y - 1) * pointsPerRow + x;
                if (!hOpen[horizontalEdge] || !vOpen[verticalEdge]) {
                    continue; // điểm này đã được chord giải quyết
                }
                if (belowOpen) {
                    vOpen[verticalEdge] = false;
                    int nextY = y + 1;
                    while (nextY < mapHeight) {
                        int nextEdge = nextY * pointsPerRow + x;
                        if (!(vOpen[nextEdge]
                                && hOpen[nextY * mapWidth + x - 1]
                                && hOpen[nextY * mapWidth + x])) {
                            break;
                        }
                        vOpen[nextEdge] = false;
                        nextY++;
                    }
                } else {
                    vOpen[verticalEdge] = false;
                    int nextY = y - 1;
                    while (nextY > 0) {
                        int nextEdge = (nextY - 1) * pointsPerRow + x;
                        if (!(vOpen[nextEdge]
                                && hOpen[nextY * mapWidth + x - 1]
                                && hOpen[nextY * mapWidth + x])) {
                            break;
                        }
                        vOpen[nextEdge] = false;
                        nextY--;
                    }
                }
            }
        }

        // ## 9 - tìm góc bắt đầu mỗi rectangle trên lưới đã cắt.
        // Góc hợp lệ có cạnh trái và cạnh trên đều đóng.
        int rectangleCount = 0;
        for (int y = 0; y < mapHeight; y++) {
            int verticalBase = y * pointsPerRow;
            int horizontalBase = y * mapWidth;
            for (int x = 0; x < mapWidth; x++) {
                if (!vOpen[verticalBase + x] && !hOpen[horizontalBase + x]) {
                    rectangleCount++;
                }
            }
        }
        RecStoreByInt rectangles = new RecStoreByInt(5 * rectangleCount);
        for (int y = 0; y < mapHeight; y++) {
            int verticalBase = y * pointsPerRow;
            int horizontalBase = y * mapWidth;
            for (int x = 0; x < mapWidth; x++) {
                if (vOpen[verticalBase + x] || hOpen[horizontalBase + x]) {
                    continue;
                }
                int width = 1;
                while (x + width < mapWidth && vOpen[verticalBase + x + width]) {
                    width++;
                }
                int height = 1;
                while (y + height < mapHeight && hOpen[(y + height) * mapWidth + x]) {
                    height++;
                }
                rectangles.addRect(x, y, width, height, cellIDs[horizontalBase + x]);
            }
        }
        return rectangles;
    }

    // Step 3.1 - chọn tập chord không cắt nhau từ đồ thị hai phía.
    // Dùng matching để áp dụng quy tắc của Konig.
    static void maxIndependentSet(int horizontalCount, int verticalCount,
            int[] off, int[] adj, boolean[] selectedHorizontal, boolean[] selectedVertical) {
        int[] matchL = new int[horizontalCount];
        int[] matchR = new int[verticalCount];
        Arrays.fill(matchL, -1);
        Arrays.fill(matchR, -1);

        int matched = karpSipserHere(horizontalCount, verticalCount, off, adj, matchL, matchR);
        matched += pothenFan(horizontalCount, verticalCount, off, adj, matchL, matchR);
        lastMatching = matched;

        // BFS các đường luân phiên bắt đầu từ chord ngang chưa được ghép.
        boolean[] visitedL = new boolean[horizontalCount];
        boolean[] visitedR = new boolean[verticalCount];
        int[] queue = new int[horizontalCount];
        int head = 0, tail = 0;
        for (int u = 0; u < horizontalCount; u++) {
            if (matchL[u] < 0) {
                visitedL[u] = true;
                queue[tail++] = u;
            }
        }
        while (head < tail) {
            int u = queue[head++];
            for (int k = off[u]; k < off[u + 1]; k++) {
                int v = adj[k];
                if (visitedR[v]) {
                    continue;
                }
                visitedR[v] = true;
                int w = matchR[v];
                if (w >= 0 && !visitedL[w]) {
                    visitedL[w] = true;
                    queue[tail++] = w;
                }
            }
        }
        for (int i = 0; i < horizontalCount; i++) {
            selectedHorizontal[i] = visitedL[i];
        }
        for (int j = 0; j < verticalCount; j++) {
            selectedVertical[j] = !visitedR[j];
        }
    }

    // Step 3.2 - Pothen-Fan: tìm thêm đường tăng để đạt matching cực đại.
    // DFS dùng mảng như stack, không gọi đệ quy.
    static int pothenFan(int horizontalCount, int verticalCount,
            int[] off, int[] adj, int[] matchL, int[] matchR) {
        int[] look = new int[horizontalCount];
        System.arraycopy(off, 0, look, 0, horizontalCount);
        int[] iterator = new int[horizontalCount];
        int[] visited = new int[verticalCount];
        int[] stackL = new int[horizontalCount + 1];
        int[] stackR = new int[horizontalCount + 1];
        int phase = 0, total = 0;
        hitDeadline = false;

        while (true) {
            if (System.nanoTime() > deadline) {
                hitDeadline = true;
                break;
            }
            phase++;
            boolean forward = (phase & 1) == 1;
            int augmented = 0;
            for (int root = 0; root < horizontalCount; root++) {
                if (matchL[root] >= 0) {
                    continue;
                }
                if ((root & 1023) == 0 && System.nanoTime() > deadline) {
                    hitDeadline = true;
                    break;
                }
                int stackSize = 1;
                stackL[0] = root;
                iterator[root] = forward ? off[root] : off[root + 1] - 1;
                while (stackSize > 0) {
                    int u = stackL[stackSize - 1];
                    int freeV = -1;
                    // Ưu tiên kiểm tra xem có chord dọc chưa ghép nào ở ngay cạnh.
                    while (look[u] < off[u + 1]) {
                        int v = adj[look[u]++];
                        if (matchR[v] < 0) {
                            freeV = v;
                            break;
                        }
                    }
                    if (freeV >= 0) {
                        stackR[stackSize - 1] = freeV;
                        for (int t = stackSize - 1; t >= 0; t--) {
                            int uu = stackL[t], vv = stackR[t];
                            matchL[uu] = vv;
                            matchR[vv] = uu;
                        }
                        augmented++;
                        break;
                    }
                    boolean pushed = false;
                    if (forward) {
                        int end = off[u + 1];
                        while (iterator[u] < end) {
                            int v = adj[iterator[u]++];
                            if (visited[v] == phase) {
                                continue;
                            }
                            visited[v] = phase;
                            int w = matchR[v];
                            stackR[stackSize - 1] = v;
                            stackL[stackSize++] = w;
                            iterator[w] = off[w];
                            pushed = true;
                            break;
                        }
                    } else {
                        int begin = off[u];
                        while (iterator[u] >= begin) {
                            int v = adj[iterator[u]--];
                            if (visited[v] == phase) {
                                continue;
                            }
                            visited[v] = phase;
                            int w = matchR[v];
                            stackR[stackSize - 1] = v;
                            stackL[stackSize++] = w;
                            iterator[w] = off[w + 1] - 1;
                            pushed = true;
                            break;
                        }
                    }
                    if (!pushed) {
                        stackSize--;
                    }
                }
            }
            total += augmented;
            if (augmented == 0 || hitDeadline) {
                break;
            }
        }
        lastPhases = phase;
        return total;
    }

    // Step 3.3 - Karp-Sipser: chọn cặp dễ ghép trước để giảm việc tìm đường tăng.
    static int karpSipserHere(int horizontalCount, int verticalCount,
            int[] off, int[] adj, int[] matchL, int[] matchR) {
        int edgeCount = off[horizontalCount];
        int nodeCount = horizontalCount + verticalCount;

        // Đồ thị đảo chiều: từ chord dọc truy ra các chord ngang kề nó.
        int[] reverseOff = new int[verticalCount + 1];
        for (int k = 0; k < edgeCount; k++) {
            reverseOff[adj[k] + 1]++;
        }
        for (int v = 0; v < verticalCount; v++) {
            reverseOff[v + 1] += reverseOff[v];
        }
        int[] reverseAdj = new int[edgeCount];
        int[] fill = new int[verticalCount];
        System.arraycopy(reverseOff, 0, fill, 0, verticalCount);
        for (int u = 0; u < horizontalCount; u++) {
            for (int k = off[u]; k < off[u + 1]; k++) {
                reverseAdj[fill[adj[k]]++] = u;
            }
        }

        // deg là số đỉnh kề vẫn còn có khả năng ghép.
        int[] degree = new int[nodeCount];
        for (int u = 0; u < horizontalCount; u++) {
            degree[u] = off[u + 1] - off[u];
        }
        for (int v = 0; v < verticalCount; v++) {
            degree[horizontalCount + v] = reverseOff[v + 1] - reverseOff[v];
        }
        RecStoreByInt degreeOneNodes = new RecStoreByInt(1024);
        for (int x = 0; x < nodeCount; x++) {
            if (degree[x] == 1) {
                degreeOneNodes.add(x);
            }
        }

        int matched = 0;
        int scan = 0;
        while (true) {
            int x = -1;
            while (degreeOneNodes.size > 0) {
                int candidate = degreeOneNodes.data[--degreeOneNodes.size];
                boolean alreadyMatched = candidate < horizontalCount
                        ? matchL[candidate] >= 0
                        : matchR[candidate - horizontalCount] >= 0;
                if (!alreadyMatched && degree[candidate] == 1) {
                    x = candidate;
                    break;
                }
            }
            if (x < 0) {
                while (scan < nodeCount &&
                        (degree[scan] == 0 || (scan < horizontalCount
                                ? matchL[scan] >= 0
                                : matchR[scan - horizontalCount] >= 0))) {
                    scan++;
                }
                if (scan == nodeCount) {
                    break;
                }
                x = scan;
            }

            int y = -1; // tìm đỉnh kề chưa được ghép
            if (x < horizontalCount) {
                for (int k = off[x]; k < off[x + 1]; k++) {
                    if (matchR[adj[k]] < 0) {
                        y = horizontalCount + adj[k];
                        break;
                    }
                }
            } else {
                int v = x - horizontalCount;
                for (int k = reverseOff[v]; k < reverseOff[v + 1]; k++) {
                    if (matchL[reverseAdj[k]] < 0) {
                        y = reverseAdj[k];
                        break;
                    }
                }
            }
            if (y < 0) {
                degree[x] = 0;
                continue;
            }
            int u = x < horizontalCount ? x : y;
            int v = (x < horizontalCount ? y : x) - horizontalCount;
            matchL[u] = v;
            matchR[v] = u;
            matched++;

            // Các đỉnh chưa ghép kề cặp mới sẽ mất đi một lựa chọn.
            for (int k = off[u]; k < off[u + 1]; k++) {
                int w = adj[k];
                if (matchR[w] < 0 && --degree[horizontalCount + w] == 1) {
                    degreeOneNodes.add(horizontalCount + w);
                }
            }
            for (int k = reverseOff[v]; k < reverseOff[v + 1]; k++) {
                int w = reverseAdj[k];
                if (matchL[w] < 0 && --degree[w] == 1) {
                    degreeOneNodes.add(w);
                }
            }
        }
        return matched;
    }
}
