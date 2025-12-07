#!/bin/bash
# Script to help identify remaining Chinese strings in Java source files
# This is for reference only - manual fixes are still needed

echo "Searching for Chinese strings in Java files..."
find src/main/java -name "*.java" -type f -exec grep -Hn '"[^"]*[\u4e00-\u9fff]' {} \;
echo "Search complete"


