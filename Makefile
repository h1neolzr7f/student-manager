.PHONY: build test demo db-up db-down clean

build:
	mkdir -p out/main
	javac -encoding UTF-8 -d out/main $$(find src -name '*.java')

test: build
	mkdir -p out/test
	javac -encoding UTF-8 -cp out/main -d out/test $$(find test -name '*.java')
	java -cp out/main:out/test com.tzz.student.StudentManagerTest

demo: build
	java -cp out/main com.tzz.student.StudentManagerApp --demo

db-up:
	docker compose up -d

db-down:
	docker compose down -v

clean:
	rm -rf out
