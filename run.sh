#!/bin/sh
# Usage: ./run.sh StoreAppDb      (other classes: StoreApp, ShopTests, DatabaseTests)
exec java -cp "out:lib/*" "$@"
