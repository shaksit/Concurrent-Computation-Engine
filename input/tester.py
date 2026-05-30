import subprocess
import json
import os
import sys

JAR_PATH = "target/lga-1.0.jar"
THREADS = "4"

tests = [
    ("input/example1.json", "input/out1.json", False),
    ("input/example2.json", "input/out2.json", False),
    ("input/example3.json", "input/out3.json", False),
    ("input/example4.json", "input/out4.json", False),
    ("input/example5.json", "input/out5.json", False),
    ("input/example6.json", "input/out6.json", False),
    # Edge Cases & Invalid Inputs
    ("input/test_edge_1.json", "input/out_edge_1.json", False),
    ("input/test_edge_2.json", None, True),
    ("input/test_edge_3.json", None, True),
    ("input/test_invalid_1.json", None, True),
    ("input/test_invalid_2.json", None, True),
    # Stress Test
    ("input/test_stress_1.json", None, False),
    ("input/test_stress_2.json", None, False),
]

def run_test(input_file, expected_output_file, should_fail):
    print(f"Running test: {input_file} (Expect Fail: {should_fail})...")
    
    # TEMP-JAR
    generated_output = "temp_out.json"
    
    # run
    try:
        cmd = ["java", "-jar", JAR_PATH, THREADS, input_file, generated_output]
        subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=10)
    except subprocess.CalledProcessError:
        print(f"[CRITICAL FAIL] Program crashed on {input_file}")
        return
    except subprocess.TimeoutExpired:
        print(f"[FAIL] Program froze/timed out on {input_file} (Timeout=10s)")
        return

    #check
    try:
        with open(generated_output, 'r') as f1:
            try:
                actual_data = json.load(f1)
                is_json = True
            except json.JSONDecodeError:
                # If valid JSON cannot be parsed, check if it's an error string (read raw)
                f1.seek(0)
                content = f1.read()
                if "Error" in content and should_fail:
                     print(f"[PASS] {input_file} (Correctly failed)")
                     return
                else:
                    actual_data = content
                    is_json = False

        if should_fail:
             # If we expected fail, check if result is an error message
             # It could be a string "Error: ..." (if file read raw) or a dict {"error": "..."} (if json parsed)
             if (isinstance(actual_data, str) and "Error" in actual_data) or \
                (isinstance(actual_data, dict) and "error" in actual_data):
                  print(f"[PASS] {input_file} (Correctly failed)")
             else:
                  print(f"[FAIL] {input_file} (Expected failure but got valid output: {actual_data})")
             return

        # Normal verification
        if not is_json:
             print(f"[FAIL] {input_file} (Expected JSON but got raw text: {actual_data})")
             return

        if expected_output_file is None:
             print(f"[PASS] {input_file} (Stability check passed - no output validation)")
             return

        with open(expected_output_file, 'r') as f2:
            expected_data = json.load(f2)
            
        if actual_data == expected_data:
            print(f"[PASS] {input_file}")
        else:
            print(f"[FAIL] {input_file}")
            print("   (Outputs do not match JSON content)")
            
    except FileNotFoundError:
        print(f"[FAIL] Output file was not created or expected file missing.")
    except Exception as e:
        print(f"[ERROR] {e}")

# run tests
if not os.path.exists(JAR_PATH):
    print("Error: JAR file not found. Did you run 'mvn package'?")
    sys.exit(1)

print("--- Starting Tests ---")
for inp, out, fail in tests:
    run_test(inp, out, fail)
print("--- Done ---")