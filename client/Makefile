MVN := mvn

.PHONY: all build run clean rebuild release deps

all: build

build:
	$(MVN) -DskipTests package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lib

deps:
	$(MVN) dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lib

run:
	$(MVN) javafx:run

release:
	$(MVN) -DskipTests package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lib

clean:
	$(MVN) clean

rebuild: clean build
