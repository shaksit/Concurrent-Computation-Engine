package memory;

public class SharedMatrix {

    private volatile SharedVector[] vectors = {}; // underlying vectors

    public SharedMatrix() {
        this.vectors = new SharedVector[0];
    }

    public SharedMatrix(double[][] matrix) {
        vectors = new SharedVector[matrix.length];
        for (int i = 0; i < matrix.length; i++) {
            vectors[i] = new SharedVector(matrix[i], VectorOrientation.ROW_MAJOR);
        }
    }

    public void loadRowMajor(double[][] matrix) {
        SharedMatrix matrix2 = new SharedMatrix(matrix);
        this.vectors = matrix2.vectors;
    }

    public void loadColumnMajor(double[][] matrix) {

        int rows = matrix.length;
        int columns = matrix[0].length;

        this.vectors = new SharedVector[columns];

        for (int j = 0; j < columns; j++) {
            double[] column = new double[rows];
            for (int i = 0; i < rows; i++) {
                column[i] = matrix[i][j];
            }
            this.vectors[j] = new SharedVector(column, VectorOrientation.COLUMN_MAJOR);
        }
    }

    public double[][] readRowMajor() {
        acquireAllVectorReadLocks(vectors);
        try {
            if (length() == 0) {
                return new double[0][0];
            }

            int rows;
            int columns;
            boolean isRowMajor = (getOrientation() == VectorOrientation.ROW_MAJOR);
            if (isRowMajor) {
                rows = length();
                columns = vectors[0].length();
            } else {
                columns = length();
                rows = vectors[0].length();
            }
            double[][] result = new double[rows][columns];
            for (int i = 0; i < rows; i++) {
                for (int j = 0; j < columns; j++) {
                    if (isRowMajor) {
                        result[i][j] = this.get(i).get(j);
                    } else {
                        result[i][j] = this.get(j).get(i);
                    }
                }
            }
            return result;
        } finally {
            releaseAllVectorReadLocks(vectors);
        }
    }

    public SharedVector get(int index) {
        return vectors[index];
    }

    public int length() {
        return vectors.length;
    }

    public VectorOrientation getOrientation() {
        if (length() == 0) {
            return VectorOrientation.ROW_MAJOR;
        }
        return vectors[0].getOrientation();
    }

    private void acquireAllVectorReadLocks(SharedVector[] vecs) {
        for (int i = 0; i < vecs.length; i++) {
            vecs[i].readLock();
        }
    }

    private void releaseAllVectorReadLocks(SharedVector[] vecs) {
        for (int i = 0; i < vecs.length; i++) {
            vecs[i].readUnlock();
        }
    }

    // private void acquireAllVectorWriteLocks(SharedVector[] vecs) {
    //     for (int i = 0; i < vecs.length; i++) {
    //         vecs[i].writeLock();
    //     }
    // }

    // private void releaseAllVectorWriteLocks(SharedVector[] vecs) {
    //     for (int i = 0; i < vecs.length; i++) {
    //         vecs[i].writeUnlock();
    //     }
    // }

    public int getRows() {
        if (length() == 0)
            return 0;
        if (getOrientation() == VectorOrientation.ROW_MAJOR) {
            return length();
        } else {
            return get(0).length();
        }
    }

    public int getCols() {
        if (length() == 0)
            return 0;
        if (getOrientation() == VectorOrientation.ROW_MAJOR) {
            return get(0).length();
        } else {
            return length();
        }
    }
}
