DROP DATABASE IF EXISTS ticketx;
CREATE DATABASE ticketx;
USE ticketx;
CREATE TABLE users (username VARCHAR(50) PRIMARY KEY, password VARCHAR(255) NOT NULL);
CREATE TABLE movies (id INT PRIMARY KEY, name VARCHAR(100) NOT NULL, theatre VARCHAR(100) NOT NULL, genre VARCHAR(50) NOT NULL, language VARCHAR(30) NOT NULL, price DECIMAL(8,2) NOT NULL, total_seats INT NOT NULL DEFAULT 30, weekend BOOLEAN NOT NULL DEFAULT FALSE);
CREATE TABLE seats (movie_id INT NOT NULL, seat_no INT NOT NULL, is_booked BOOLEAN NOT NULL DEFAULT FALSE, PRIMARY KEY (movie_id, seat_no), FOREIGN KEY (movie_id) REFERENCES movies(id) ON DELETE CASCADE);
CREATE TABLE bookings (id INT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(50) NOT NULL, movie_id INT NOT NULL, amount DECIMAL(10,2) NOT NULL, booked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY (username) REFERENCES users(username), FOREIGN KEY (movie_id) REFERENCES movies(id)) AUTO_INCREMENT = 1001;
CREATE TABLE booking_seats (booking_id INT NOT NULL, seat_no INT NOT NULL, PRIMARY KEY (booking_id, seat_no), FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE);
CREATE TABLE swap_requests (id INT AUTO_INCREMENT PRIMARY KEY, from_user VARCHAR(50) NOT NULL, to_user VARCHAR(50) NOT NULL, movie_id INT NOT NULL, from_booking_id INT NULL, from_seat INT NOT NULL, to_booking_id INT NULL, to_seat INT NOT NULL, status VARCHAR(40) NOT NULL DEFAULT 'PENDING', created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY (from_user) REFERENCES users(username), FOREIGN KEY (to_user) REFERENCES users(username), FOREIGN KEY (movie_id) REFERENCES movies(id), FOREIGN KEY (from_booking_id) REFERENCES bookings(id) ON DELETE SET NULL, FOREIGN KEY (to_booking_id) REFERENCES bookings(id) ON DELETE SET NULL);
CREATE TABLE waiting_list (id INT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(50) NOT NULL, movie_id INT NOT NULL, joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY (username) REFERENCES users(username), FOREIGN KEY (movie_id) REFERENCES movies(id));
INSERT INTO movies (id,name,theatre,genre,language,price,total_seats,weekend) VALUES
(1,'Interstellar','PVR Cinemas','Sci-Fi','English',180,30,FALSE),(2,'Interstellar','INOX','Sci-Fi','English',170,30,FALSE),
(3,'Inception','PVR Cinemas','Thriller','English',150,30,FALSE),(4,'Leo','INOX','Action','Tamil',160,30,TRUE),
(5,'Leo','PVR Cinemas','Action','Tamil',150,30,TRUE),(6,'Dragon','INOX','Comedy','Tamil',130,30,FALSE),
(7,'Avengers','PVR Cinemas','Action','English',200,30,TRUE),(8,'Avengers','Escape Cinemas','Action','English',190,30,TRUE);
INSERT INTO seats (movie_id, seat_no, is_booked)
WITH RECURSIVE nums AS (SELECT 1 AS n UNION ALL SELECT n+1 FROM nums WHERE n < 30)
SELECT m.id, nums.n, FALSE FROM movies m JOIN nums ON nums.n <= m.total_seats;
UPDATE seats SET is_booked = TRUE WHERE movie_id = 1 AND seat_no IN (5,15,25);
