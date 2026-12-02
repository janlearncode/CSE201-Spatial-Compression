import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Arrays;

public class Benchmark {

    // Chạy "java Main" đúng một lần, trả về số mili giây đã trôi qua
    static long runOnce(File inputFile, File outputFile) throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder("java", "Main");
        builder.redirectInput(inputFile);
        builder.redirectOutput(outputFile);
        builder.redirectError(ProcessBuilder.Redirect.INHERIT);

        long startNanos = System.nanoTime();
        Process process = builder.start();
        int exitCode = process.waitFor();
        long endNanos = System.nanoTime();

        if (exitCode != 0) {
            System.out.println("Main exited with code " + exitCode);
        }
        return (endNanos - startNanos) / 1_000_000;
    }

    // Lấy số ở giữa sau khi sắp xếp (với 3 lần chạy: lần nhanh thứ hai)
    static long medianOf(long[] times) {
        long[] sortedTimes = times.clone();
        Arrays.sort(sortedTimes);
        return sortedTimes[sortedTimes.length / 2];
    }

    // Chạy "java Validator <input> <output>", trả về dòng đầu tiên nó in ra
    static String runValidator(File inputFile, File outputFile) throws IOException, InterruptedException {
        ProcessBuilder builder = new ProcessBuilder("java", "Validator", inputFile.getPath(), outputFile.getPath());
        builder.redirectError(ProcessBuilder.Redirect.INHERIT);
        Process process = builder.start();

        String resultLine;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            resultLine = reader.readLine();
        }
        process.waitFor();
        if (resultLine == null) {
            resultLine = "FAIL validator printed nothing";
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

    public static void main(String[] args) throws Exception {
        File testsFolder = new File(args[0]);
        int runsPerMap = 3;

        System.out.println(String.format("%-5s %-10s %-9s %s", "map", "median_ms", "baseline", "validator"));
        for (int mapNumber = 0; mapNumber <= 8; mapNumber++) {
            File inputFile = new File(testsFolder, mapNumber + ".in");
            if (!inputFile.exists()) {
                continue;
            }

            File outputFile = File.createTempFile("bench_" + mapNumber + "_", ".out");
            outputFile.deleteOnExit();

            long[] times = new long[runsPerMap];
            for (int runIndex = 0; runIndex < runsPerMap; runIndex++) {
                times[runIndex] = runOnce(inputFile, outputFile);
            }
            long medianMillis = medianOf(times);
            String validatorLine = runValidator(inputFile, outputFile);

            System.out.println(String.format("%-5d %-10d %-9s %s",
                    mapNumber, medianMillis, baselineFor(mapNumber), validatorLine));
        }
    }
}