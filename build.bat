@echo off
cd /d "%~dp0"
if not exist out mkdir out
if not exist lib mkdir lib
javac -encoding UTF-8 -d out src\dailynest\*.java && echo Build OK

db.host=localhost
db.port=3306
db.name=dailynest
db.user=root
db.password=