package scheduling;

import java.util.concurrent.PriorityBlockingQueue;
// import java.util.ArrayList;
// import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class TiredExecutor {

    private final TiredThread[] workers;
    private final PriorityBlockingQueue<TiredThread> idleMinHeap = new PriorityBlockingQueue<>();
    private final AtomicInteger inFlight = new AtomicInteger(0);

    public TiredExecutor(int numThreads) {
        workers = new TiredThread[numThreads];
        for (int i = 0; i < workers.length; i++) {
            workers[i] = new TiredThread(i, Math.random() + 0.5);
            idleMinHeap.add(workers[i]);
            workers[i].start();
        }
    }

    public void submit(Runnable task) {
        try {
            inFlight.incrementAndGet();
            TiredThread worker = idleMinHeap.take();

            Runnable wrappedTask = () -> {
                try {
                    task.run();
                } catch (Throwable e) {
                    e.printStackTrace();
                    System.err.println("Thread didnt ran the task.");
                } finally {
                    idleMinHeap.add(worker);
                    if (inFlight.decrementAndGet() == 0) {
                        synchronized (this) {
                            notifyAll();
                        }
                    }
                }
            };
            worker.newTask(wrappedTask);
        } catch (Exception e) {
            inFlight.decrementAndGet();
            System.err.println("Submit task failed in thread.");
        }
    }

    public void submitAll(Iterable<Runnable> tasks) {
        for (Runnable task : tasks) {
            submit(task);
        }
        synchronized (this) {
            while (inFlight.get() > 0) {
                try {
                    wait();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }

    }

    public void shutdown() throws InterruptedException {
        for (int i = 0; i < workers.length; i++) {
            workers[i].shutdown();
        }
    }

    public synchronized String getWorkerReport() {
        StringBuilder report = new StringBuilder();
        report.append("Worker Report:\n");
        report.append("--------------------------------------------------\n");
        for (TiredThread worker : workers) {
            report.append(String.format("Worker %d (FF=%.2f): Used=%d ms, Idle=%d ms, Fatigue=%.2f\n",
                    worker.getWorkerId(),
                    worker.getFatigue() / worker.getTimeUsed(),
                    worker.getTimeUsed() / 1_000_000,
                    worker.getTimeIdle() / 1_000_000,
                    worker.getFatigue() / 1_000_000));
        }
        return report.toString();
    }


// public synchronized String getWorkerReport() {
//     // return readable statistics for each worker
//     StringBuilder ret = new StringBuilder();
//     for(TiredThread worker: workers){
//         String report = String.format("Worker %d: Time Used = %d ns, Time Idle = %d ns, Fatigue = %,2f\n",
//                 worker.getWorkerId(),
//                 worker.getTimeUsed(),
//                 worker.getTimeIdle(),
//                 worker.getFatigue());
//         ret.append(report);
//     }
//     double averageFatigue = 0.0;
//     for(TiredThread worker: workers){
//         averageFatigue += worker.getFatigue();
//     }
//     averageFatigue /= workers.length;
//     ret.append(String.format("Average Fatigue: %.2f\n", averageFatigue));
//     double fairness = 0.0;
//     for(TiredThread worker: workers){
//         fairness += Math.pow(worker.getFatigue() - averageFatigue, 2);
//     }
//     ret.append("Fairness value: " + String.format("%.2f\n", fairness));
//     return ret.toString();
// }



}
