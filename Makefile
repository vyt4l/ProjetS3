LEVEL = levels/01_premiere_livraison.json

all:
	mkdir -p build
	javac -encoding UTF-8 -cp lib/gson.jar -d build src/*.java src/*/*.java
	cd build && jar xf ../lib/gson.jar
	jar --create --file robot.jar --main-class Main -C build .

test: all
	python3 tests/tester_contrat.py

run: all
	java -jar robot.jar $(LEVEL)

solve: all
	java -jar robot.jar $(LEVEL) --solve

clean:
	rm -rf build robot.jar
