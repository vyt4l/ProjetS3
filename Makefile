JAR := robot.jar
LEVEL ?= levels/01_premiere_livraison.json
JAVA ?= java

.PHONY: all jar test run solve clean

all: $(JAR)

jar: $(JAR)

$(JAR): $(wildcard src/*.java src/*/*.java) lib/gson.jar construire.sh
	./construire.sh

test: $(JAR)
	python3 tests/tester_contrat.py

run: $(JAR)
	$(JAVA) -jar $(JAR) $(LEVEL)

solve: $(JAR)
	$(JAVA) -jar $(JAR) $(LEVEL) --solve

clean:
	rm -rf build $(JAR)
