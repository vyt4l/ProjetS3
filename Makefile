SHELL := /usr/bin/env bash

JAR := robot.jar
LEVEL ?= levels/01_premiere_livraison.json
VERIFIER ?= /mnt/games/revision/fac_cmtm/eprel-cours/Programmation Java 3/ressources/verifier_exemple.py
SOURCES := $(shell find src -type f -name '*.java' | sort)

# Détection automatique d'un JDK >= 21 (JAVA_HOME, PATH, puis /usr/lib/jvm)
JDK_BIN := $(shell \
	for candidat in "$${JAVA_HOME:+$${JAVA_HOME}/bin/javac}" "$$(command -v javac 2>/dev/null || true)" /usr/lib/jvm/java-21*/bin/javac /usr/lib/jvm/*/bin/javac; do \
		if [ -n "$$candidat" ] && [ -x "$$candidat" ] && "$$candidat" --release 21 -version >/dev/null 2>&1; then \
			reel="$$(readlink -f "$$candidat" 2>/dev/null || printf '%s' "$$candidat")"; \
			dirname "$$reel"; \
			break; \
		fi; \
	done)

JAVA_BIN := $(if $(JDK_BIN),$(JDK_BIN)/java,java)

.DEFAULT_GOAL := all
.PHONY: all jar build test verifier run solve clean help

all: jar

jar: $(JAR)

build: jar

$(JAR): $(SOURCES) lib/gson.jar construire.sh
	bash ./construire.sh

test: jar
	python3 tests/tester_contrat.py

verifier: jar
	@if [ ! -f "$(VERIFIER)" ]; then \
		echo "Erreur : script verifier_exemple.py introuvable : $(VERIFIER)" >&2; \
		exit 1; \
	fi
	PATH="$(if $(JDK_BIN),$(JDK_BIN):,)$$PATH" python3 "$(VERIFIER)" "$(JAR)"

run: jar
	"$(JAVA_BIN)" -jar "$(JAR)" "$(LEVEL)"

solve: jar
	"$(JAVA_BIN)" -jar "$(JAR)" "$(LEVEL)" --solve

clean:
	rm -rf build "$(JAR)"

help:
	@echo "Cibles disponibles :"
	@echo "  make [all|jar|build]       Compile (Java 21) et construit le JAR autonome $(JAR)"
	@echo "  make test                  Exécute la suite complète (unitaires + contrat + niveaux)"
	@echo "  make verifier              Exécute le script officiel verifier_exemple.py"
	@echo "  make run [LEVEL=...]       Lance le mode interactif (défaut : $(LEVEL))"
	@echo "  make solve [LEVEL=...]     Lance le solveur BFS sur un niveau (défaut : $(LEVEL))"
	@echo "  make clean                 Supprime build/ et $(JAR)"
