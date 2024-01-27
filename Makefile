MVN ?= mvn

.PHONY: build test lint dump arqc clean

build:
	$(MVN) -B -q package -DskipTests

test:
	$(MVN) -B verify

# no linter wired in yet, compiler warnings are the lint for now
lint:
	$(MVN) -B -q compile -Dmaven.compiler.showWarnings=true

dump: build
	java -jar target/emv.jar dump examples/online-arqc.json

arqc: build
	java -jar target/emv.jar arqc examples/online-arqc.json --imk 0123456789ABCDEFFEDCBA9876543210

clean:
	rm -rf target
