import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

public class Benchmark {

    static final int TIME_LIMIT_SECONDS = 5; // đề: 5 giây mỗi bản đồ, tính cả khởi động
    static final long TIMED_OUT = -1; // runOnce trả về khi chạy quá giờ
    static final long CRASHED = -2; // runOnce trả về khi Compressor thoát với mã khác 0

    // Chạy "java <compressorClass>" đúng một lần.
    // Trả về số mili giây đã trôi qua, hoặc TIMED_OUT / CRASHED nếu có sự cố.
    static long runOnce(String compressorClass, File inputFile, File outputFile)
            throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder("java", compressorClass);
        builder.redirectInput(inputFile);
        builder.redirectOutput(outputFile);
        builder.redirectError(ProcessBuilder.Redirect.INHERIT);

        long startNanos = System.nanoTime();
        Process process = builder.start();
        boolean finishedInTime = process.waitFor(TIME_LIMIT_SECONDS, TimeUnit.SECONDS);
        long endNanos = System.nanoTime();

        if (!finishedInTime) {
            process.destroyForcibly();
            process.waitFor();
            return TIMED_OUT;
        }
        if (process.exitValue() != 0) {
            return CRASHED;
        }
        return (endNanos - startNanos) / 1_000_000;
    }

    // Lấy số ở giữa sau khi sắp xếp (với 3 lần chạy: lần nhanh thứ hai)
    static long medianOf(long[] times) {
        long[] sortedTimes = times.clone();
        Arrays.sort(sortedTimes);
        return sortedTimes[sortedTimes.length / 2];
    }

    // Chạy "java Validator <input> <output>", trả về dòng kết quả của nó.
    // Validator hợp lệ chỉ có hai kiểu: "PASS ..." với mã thoát 0, hoặc "FAIL ..." với mã thoát 1.
    // Bất kỳ kiểu nào khác (không in gì, sập, không tìm thấy Validator...) là lỗi của chính Validator.
    static String runValidator(File inputFile, File outputFile) throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder("java", "Validator", inputFile.getPath(), outputFile.getPath());
        builder.redirectError(ProcessBuilder.Redirect.INHERIT);
        Process process = builder.start();

        String resultLine;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            resultLine = reader.readLine();
        }
        int exitCode = process.waitFor();

        boolean validPass = resultLine != null && resultLine.startsWith("PASS") && exitCode == 0;
        boolean validFail = resultLine != null && resultLine.startsWith("FAIL") && exitCode == 1;
        if (!validPass && !validFail) {
            String shownLine = (resultLine == null) ? "no output" : resultLine;
            return "VALIDATOR ERROR (exit code " + exitCode + "): " + shownLine;
        }
        return resultLine;
    }

    // Số vùng của BaselineBasicCompression theo đề (chỉ có cho 1.in, 3.in, 4.in)
    static String baselineFor(int mapNumber) {
        if (mapNumber == 1) {
            return "11";
        }
        if (mapNumber == 3) {
            return "20";
        }
        if (mapNumber == 4) {
            return "294";
        }
        return "-";
    }

    static void printRow(int mapNumber, String medianText, String status) {
        System.out.println(String.format("%-5d %-10s %-9s %s", mapNumber, medianText, baselineFor(mapNumber), status));
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.out.println("usage: java Benchmark <tests-folder> [CompressorClass]");
            System.exit(1);
        }
        File testsFolder = new File(args[0]);
        String compressorClass = "Main"; // mặc định chạy "java Main" như đề
        if (args.length >= 2) {
            compressorClass = args[1]; // ví dụ CompressorV1, CompressorV2
        }
        int runsPerMap = 3;
        int mapsPassed = 0;
        int mapsNotPassed = 0;

        System.out.println("compressor: " + compressorClass);
        System.out.println(String.format("%-5s %-10s %-9s %s", "map", "median_ms", "baseline", "result"));
        for (int mapNumber = 0; mapNumber <= 8; mapNumber++) {
            File inputFile = new File(testsFolder, mapNumber + ".in");
            if (!inputFile.exists()) {
                printRow(mapNumber, "-", "MISSING input file " + inputFile.getPath());
                mapsNotPassed++;
                continue;
            }

            File outputFile = File.createTempFile("bench_" + mapNumber + "_", ".out");
            outputFile.deleteOnExit();

            long[] times = new long[runsPerMap];
            String problem = null;
            for (int runIndex = 0; runIndex < runsPerMap; runIndex++) {
                long elapsedMillis = runOnce(compressorClass, inputFile, outputFile);
                if (elapsedMillis == TIMED_OUT) {
                    problem = "TIMEOUT (more than " + TIME_LIMIT_SECONDS + " s)";
                    break;
                }
                if (elapsedMillis == CRASHED) {
                    problem = "CRASH (compressor exit code is not 0)";
                    break;
                }
                times[runIndex] = elapsedMillis;
            }
            if (problem != null) {
                printRow(mapNumber, "-", problem);
                mapsNotPassed++;
                continue;
            }

            long medianMillis = medianOf(times);
            String validatorLine = runValidator(inputFile, outputFile);
            printRow(mapNumber, String.valueOf(medianMillis), validatorLine);
            if (validatorLine.startsWith("PASS")) {
                mapsPassed++;
            } else {
                mapsNotPassed++;
            }
        }

        System.out.println("summary: " + mapsPassed + " of " + (mapsPassed + mapsNotPassed) + " maps PASS");
        if (mapsNotPassed > 0) {
            System.exit(1);
        }
    }
}