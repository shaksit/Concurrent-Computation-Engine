package spl.lae;

import parser.*;
import memory.*;
import scheduling.*;

import java.util.ArrayList;
import java.util.List;

public class LinearAlgebraEngine {

    private SharedMatrix leftMatrix = new SharedMatrix();
    private SharedMatrix rightMatrix = new SharedMatrix();
    private TiredExecutor executor;

    public LinearAlgebraEngine(int numThreads) {
        executor = new TiredExecutor(numThreads);
    }

    public ComputationNode run(ComputationNode computationRoot) {
        // TODO: resolve computation tree step by step until final matrix is produced
        try {
            while (computationRoot.getNodeType() != ComputationNodeType.MATRIX) {
                ComputationNode resolvable = computationRoot.findResolvable();
                if (resolvable.getChildren().size() > 2) {
                    resolvable.associativeNesting();
                    resolvable = resolvable.findResolvable();
                }
                loadAndCompute(resolvable);
                resolvable.resolve(leftMatrix.readRowMajor());
            }
        } finally {
            try {
                executor.shutdown();
            } catch (Exception e) {
                System.err.println("executor didnt shutdown properly");
            }
        }

        return computationRoot;
    }

    public void loadAndCompute(ComputationNode node) {
        // TODO: load operand matrices
        // TODO: create compute tasks & submit tasks to executor
        List<ComputationNode> childrenList = node.getChildren();
        List<Runnable> taskList;

        leftMatrix.loadRowMajor(childrenList.get(0).getMatrix());

        switch (node.getNodeType()) {
            case ComputationNodeType.ADD:
                rightMatrix.loadRowMajor(childrenList.get(1).getMatrix());
                if (leftMatrix.getRows() != rightMatrix.getRows() || leftMatrix.getCols() != rightMatrix.getCols()) {
                    throw new IllegalArgumentException("Dimension mismatch for ADD: " +
                            leftMatrix.getRows() + "x" + leftMatrix.getCols() + " vs " +
                            rightMatrix.getRows() + "x" + rightMatrix.getCols());
                }
                taskList = createAddTasks();
                break;
            case ComputationNodeType.MULTIPLY:
                rightMatrix.loadColumnMajor(childrenList.get(1).getMatrix());
                if (leftMatrix.getCols() != rightMatrix.getRows()) {
                    throw new IllegalArgumentException("Dimension mismatch for MULTIPLY: " +
                            leftMatrix.getRows() + "x" + leftMatrix.getCols() + " vs " +
                            rightMatrix.getRows() + "x" + rightMatrix.getCols());
                }
                taskList = createMultiplyTasks();
                break;
            case ComputationNodeType.NEGATE:
                taskList = createNegateTasks();
                break;
            case ComputationNodeType.TRANSPOSE:
                taskList = createTransposeTasks();
                break;
            default:
                return;
        }
        executor.submitAll(taskList);
    }

    public List<Runnable> createAddTasks() {
        // TODO: return tasks that perform row-wise addition
        List<Runnable> taskList = new ArrayList<>();
        for (int i = 0; i < leftMatrix.length(); i++) {
            final int row = i;
            taskList.add(() -> {
                leftMatrix.get(row).add(rightMatrix.get(row));
            });
        }
        return taskList;
    }

    public List<Runnable> createMultiplyTasks() {
        // TODO: return tasks that perform row × matrix multiplication
        List<Runnable> taskList = new ArrayList<>();
        for (int i = 0; i < leftMatrix.length(); i++) {
            final int row = i;
            taskList.add(() -> {
                leftMatrix.get(row).vecMatMul(rightMatrix);
            });
        }
        return taskList;
    }

    public List<Runnable> createNegateTasks() {
        // TODO: return tasks that negate rows
        List<Runnable> taskList = new ArrayList<>();
        for (int i = 0; i < leftMatrix.length(); i++) {
            final int row = i;
            taskList.add(() -> {
                leftMatrix.get(row).negate();
            });
        }
        return taskList;
    }

    public List<Runnable> createTransposeTasks() {
        // TODO: return tasks that transpose rows
        List<Runnable> taskList = new ArrayList<>();
        for (int i = 0; i < leftMatrix.length(); i++) {
            final int row = i;
            taskList.add(() -> {
                leftMatrix.get(row).transpose();
            });
        }
        return taskList;
    }

    public String getWorkerReport() {
        // TODO: return summary of worker activity
        return executor.getWorkerReport();
    }
}
