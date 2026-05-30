package memory;

// import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;

public class SharedVector {

    private double[] vector;
    private VectorOrientation orientation;
    private ReadWriteLock lock = new java.util.concurrent.locks.ReentrantReadWriteLock();

    public SharedVector(double[] vector, VectorOrientation orientation) {
        // for (int i = 0; i < vector.length; i++) {
        // this.vector[i] = vector[i];
        // }
        this.vector = vector;
        this.orientation = orientation;
    }

    public double get(int index) {
        readLock();
        double toReturn = vector[index];
        readUnlock();
        return toReturn;
    }

    public int length() {
        return vector.length;
    }

    public VectorOrientation getOrientation() {
        return orientation;
    }

    public void writeLock() {
        lock.writeLock().lock();
    }

    public void writeUnlock() {
        lock.writeLock().unlock();
    }

    public void readLock() {
        lock.readLock().lock();
    }

    public void readUnlock() {
        lock.readLock().unlock();
    }

    public void transpose() {
        writeLock();
        if (orientation == VectorOrientation.ROW_MAJOR) {
            orientation = VectorOrientation.COLUMN_MAJOR;
        } else {
            orientation = VectorOrientation.ROW_MAJOR;
        }
        writeUnlock();
    }

    public void add(SharedVector other) {
        writeLock();
        for (int i = 0; i < vector.length; i++) {
            this.vector[i] += other.get(i);
        }
        writeUnlock();
    }

    public void negate() {
        writeLock();
        for (int i = 0; i < vector.length; i++) {
            this.vector[i] = -this.vector[i];
        }
        writeUnlock();
    }

    public double dot(SharedVector other) {
        readLock();
        try {
            double retValue = 0;
            for (int i = 0; i < vector.length; i++) {
                retValue += this.vector[i] * other.get(i);
            }
            return retValue;
        } finally {
            readUnlock();
        }
    }

    public void vecMatMul(SharedMatrix matrix) {
        writeLock();
        try {
            double[] result = new double[matrix.length()];

            for (int j = 0; j < result.length; j++) {
                result[j] = this.dot(matrix.get(j));
            }
            this.vector = result;
        } finally {
            writeUnlock();
        }
    }
}
