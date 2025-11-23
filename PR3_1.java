import java.util.Random;
import java.util.Scanner;
import java.util.concurrent.*;
import java.util.ArrayList;
import java.util.List;

public class PR3_1 {

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== Попарна сума елементів масиву ===");
        int size = getValidInt(scanner, "Введіть кількість елементів масиву (наприклад, 1000000): ");
        int min = getValidInt(scanner, "Введіть мінімальне значення елемента: ");
        int max = getValidInt(scanner, "Введіть максимальне значення елемента: ");

        int[] array = generateArray(size, min, max);

        if (size <= 20) {
            System.out.print("Згенерований масив: ");
            for (int i : array) System.out.print(i + " ");
            System.out.println();
        } else {
            System.out.println("Масив згенеровано (вивід пропущено через великий розмір).");
        }

        System.out.println("\n--- Start Work Stealing (ForkJoinPool) ---");
        long startStealing = System.nanoTime();
        
        ForkJoinPool pool = new ForkJoinPool();
        WorkStealingTask task = new WorkStealingTask(array, 0, array.length - 1);
        long resultStealing = pool.invoke(task);
        
        long endStealing = System.nanoTime();
        double timeStealingMs = (endStealing - startStealing) / 1_000_000.0;

        System.out.println("Результат (Stealing): " + resultStealing);
        System.out.println("Час виконання: " + timeStealingMs + " мс");

        System.out.println("\n--- Start Work Dealing (Fixed Thread Pool) ---");
        long startDealing = System.nanoTime();
        
        long resultDealing = solveWithWorkDealing(array);
        
        long endDealing = System.nanoTime();
        double timeDealingMs = (endDealing - startDealing) / 1_000_000.0;

        System.out.println("Результат (Dealing): " + resultDealing);
        System.out.println("Час виконання: " + timeDealingMs + " мс");

        System.out.println("\n--- Висновок ---");
        if (timeStealingMs < timeDealingMs) {
            System.out.println("Work Stealing був швидшим.");
        } else {
            System.out.println("Work Dealing був швидшим.");
        }
    }

    private static long solveWithWorkDealing(int[] array) {
        int processors = Runtime.getRuntime().availableProcessors();
        ExecutorService executor = Executors.newFixedThreadPool(processors);
        List<Future<Long>> results = new ArrayList<>();

        int chunkSize = (array.length - 1) / processors;
        if (chunkSize == 0) chunkSize = array.length - 1; 

        for (int i = 0; i < processors; i++) {
            final int start = i * chunkSize;
            final int end = (i == processors - 1) ? array.length - 1 : (i + 1) * chunkSize;

            if (start >= end) break;

            results.add(executor.submit(() -> {
                long sum = 0;
                for (int j = start; j < end; j++) {
                    sum += (array[j] + array[j + 1]);
                }
                return sum;
            }));
        }

        long totalSum = 0;
        try {
            for (Future<Long> f : results) {
                totalSum += f.get();
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            executor.shutdown();
        }
        return totalSum;
    }

    static class WorkStealingTask extends RecursiveTask<Long> {
        private static final int THRESHOLD = 5000;
        private int[] array;
        private int start;
        private int end;

        public WorkStealingTask(int[] array, int start, int end) {
            this.array = array;
            this.start = start;
            this.end = end;
        }

        @Override
        protected Long compute() {
            if (end - start <= THRESHOLD) {
                long sum = 0;
                for (int i = start; i < end; i++) {
                    sum += (array[i] + array[i + 1]);
                }
                return sum;
            } else {
                int mid = start + (end - start) / 2;
                WorkStealingTask leftTask = new WorkStealingTask(array, start, mid);
                WorkStealingTask rightTask = new WorkStealingTask(array, mid, end);
                
                leftTask.fork();
                long rightResult = rightTask.compute();
                long leftResult = leftTask.join();
                
                return leftResult + rightResult;
            }
        }
    }

    // Утиліти
    private static int[] generateArray(int size, int min, int max) {
        Random rand = new Random();
        int[] arr = new int[size];
        for (int i = 0; i < size; i++) {
            arr[i] = rand.nextInt(max - min + 1) + min;
        }
        return arr;
    }

    private static int getValidInt(Scanner sc, String prompt) {
        System.out.print(prompt);
        while (!sc.hasNextInt()) {
            System.out.print("Некоректне число. Спробуйте ще раз: ");
            sc.next();
        }
        return sc.nextInt();
    }
}