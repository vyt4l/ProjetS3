JAR := robot.jar
LEVEL ?= levels/01_premiere_livraison.json
JAVA := $(shell if javac --release 21 -version >/dev/null 2>&1; then echo java; else for d in /usr/lib/jvm/java-21*/bin /usr/lib/jvm/java-*/bin; do if [ -x "$$d/javac" ] && "$$d/javac" --release 21 -version >/dev/null 2>&1; then echo "$$d/java"; break; fi; done; fi)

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
