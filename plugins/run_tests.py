#!/usr/bin/env python3
"""
Test runner for Omnix Python plugins.
Discovers and executes all tests in plugins/tests/ against the canonical
Compose Resources bundled plugins (shared/src/commonMain/composeResources/files/plugins/).
"""
import sys
import unittest
from pathlib import Path

def main():
    repo_root = Path(__file__).resolve().parent.parent
    tests_dir = repo_root / "plugins" / "tests"

    print(f"Discovering and running plugin tests in {tests_dir}...")
    loader = unittest.TestLoader()
    suite = loader.discover(start_dir=str(tests_dir), pattern="test_*.py")
    runner = unittest.TextTestRunner(verbosity=2)
    result = runner.run(suite)

    sys.exit(0 if result.wasSuccessful() else 1)

if __name__ == "__main__":
    main()
