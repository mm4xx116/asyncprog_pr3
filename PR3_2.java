import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;

public class PR3_2 {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== Пошук файлів за розширенням ===");

        System.out.print("Введіть шлях до директорії (наприклад, C:\\Projects): ");
        String path = scanner.nextLine();
        
        System.out.print("Введіть розширення файлів (наприклад, .pdf або pdf): ");
        String extInput = scanner.nextLine().trim();
        final String extension = extInput.startsWith(".") ? extInput : "." + extInput;

        File startDir = new File(path);

        if (!startDir.exists() || !startDir.isDirectory()) {
            System.out.println("Помилка: вказаний шлях не існує або не є директорією.");
            return;
        }

        ForkJoinPool pool = new ForkJoinPool();
        FileSearchTask task = new FileSearchTask(startDir, extension);
        
        long startTime = System.nanoTime();
        int count = pool.invoke(task);
        long endTime = System.nanoTime();

        System.out.println("Знайдено файлів: " + count);
        System.out.println("Час виконання: " + (endTime - startTime) / 1_000_000.0 + " мс");
    }

    static class FileSearchTask extends RecursiveTask<Integer> {
        private File directory;
        private String extension;

        public FileSearchTask(File directory, String extension) {
            this.directory = directory;
            this.extension = extension.toLowerCase();
        }

        @Override
        protected Integer compute() {
            int count = 0;
            List<FileSearchTask> subTasks = new ArrayList<>();
            
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        FileSearchTask task = new FileSearchTask(file, extension);
                        task.fork();
                        subTasks.add(task);
                    } else {
                        if (file.getName().toLowerCase().endsWith(extension)) {
                            count++;
                        }
                    }
                }
            }

            for (FileSearchTask task : subTasks) {
                count += task.join();
            }
            
            return count;
        }
    }
}