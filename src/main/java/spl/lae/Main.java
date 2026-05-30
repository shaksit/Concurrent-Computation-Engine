package spl.lae;

import java.io.IOException;
import parser.*;

public class Main {
	public static void main(String[] args) throws IOException {
		if (args.length != 3) {
			System.out.println("Error: Invalid arguments. Usage: <num_threads> <input_file> <output_file>");
			return;
		}
		// System.out.println("args success");

		String inputPath = args[1];
		String outputPath = args[2];

		try {
			int threads_num = Integer.parseInt(args[0]);

			InputParser parser = new InputParser();
			ComputationNode root = parser.parse(inputPath);
			System.out.println("Parsing completed successfully!");

			LinearAlgebraEngine LAE = new LinearAlgebraEngine(threads_num);
			root = LAE.run(root);
			OutputWriter.write(root.getMatrix(), outputPath);
			// System.out.println(LAE.getWorkerReport());

		} catch (Exception e) {
			e.printStackTrace();
			try {
				OutputWriter.write("Error: " + e.getMessage(), outputPath);
			} catch (IOException ioException) {
				System.out.println("Could not write error to file");
			}
		}
	}
}