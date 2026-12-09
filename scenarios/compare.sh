#!/bin/sh
# Runs one scenario with all three strategies and prints only the statistics.
# Usage, from the project folder after `mvn package`:
#   sh scenarios/compare.sh morning-rush      (or break-time, breakdown)
if [ -z "$1" ]; then
  echo "Usage: sh scenarios/compare.sh morning-rush|break-time|breakdown"
  exit 1
fi
for strategy in nearest direction workload; do
  echo "===== $strategy ====="
  java -jar target/elevator.jar --strategy "$strategy" < "scenarios/$1.txt" \
    | grep -E "Average|Longest|completed|travelled|not served"
done
