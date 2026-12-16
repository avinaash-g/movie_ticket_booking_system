TicketX with MySQL

1. Run sql/schema.sql in MySQL Workbench (creates the ticketx database, 7 tables, 8 shows).
2. Open ticketx/data/DBConnection.java and set USER and PASSWORD.
3. Put mysql-connector-j-x.x.x.jar in a lib/ folder next to ticketx/.
4. From this folder in PowerShell:
     Remove-Item -Recurse -Force out -ErrorAction SilentlyContinue
     mkdir out
     javac -cp "lib/*" -d out (Get-ChildItem -Recurse -Filter *.java).FullName
     java -cp "out;lib/*" ticketx.Main
