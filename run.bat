@echo off
rem Usage: run.bat StoreAppDb      (other classes: StoreApp, ShopTests, DatabaseTests)
java -cp "out;lib/*" %*
