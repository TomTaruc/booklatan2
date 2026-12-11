-- Synthetic test fixture. Use a NEW local MySQL 8 instance with lower_case_table_names=1.
CREATE DATABASE booklatan_sqa;
USE booklatan_sqa;
SET FOREIGN_KEY_CHECKS=0;
CREATE TABLE `author` (
  `authorID` int NOT NULL AUTO_INCREMENT,
  `name` varchar(500) NOT NULL,
  `bio` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`authorID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `book` (
  `bookID` int NOT NULL AUTO_INCREMENT,
  `title` varchar(500) NOT NULL,
  `category` varchar(255) NOT NULL,
  `pubDate` date NOT NULL,
  `lang` varchar(255) NOT NULL,
  `_status` enum('loaned','available','not_available','reserved') DEFAULT 'not_available',
  `shelfLocation` varchar(255) DEFAULT NULL,
  `pubID` int NOT NULL,
  `libID` int NOT NULL,
  PRIMARY KEY (`bookID`),
  KEY `pubID` (`pubID`),
  KEY `libID` (`libID`),
  CONSTRAINT `book_ibfk_1` FOREIGN KEY (`pubID`) REFERENCES `publisher` (`pubID`),
  CONSTRAINT `book_ibfk_2` FOREIGN KEY (`libID`) REFERENCES `library` (`libID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `bookauthor` (
  `bookID` int NOT NULL,
  `authorID` int NOT NULL,
  PRIMARY KEY (`bookID`,`authorID`),
  KEY `authorID` (`authorID`),
  CONSTRAINT `bookauthor_ibfk_1` FOREIGN KEY (`bookID`) REFERENCES `book` (`bookID`),
  CONSTRAINT `bookauthor_ibfk_2` FOREIGN KEY (`authorID`) REFERENCES `author` (`authorID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `fine` (
  `fineID` int NOT NULL AUTO_INCREMENT,
  `staffID` int NOT NULL,
  `memberID` int NOT NULL,
  `amount` decimal(50,2) NOT NULL,
  `dateIssued` date NOT NULL,
  `_status` enum('paid','pending') DEFAULT NULL,
  `paid_date` date DEFAULT NULL,
  `description` varchar(500) DEFAULT NULL,
  `due_date` date DEFAULT NULL,
  PRIMARY KEY (`fineID`),
  KEY `memberID` (`memberID`),
  KEY `staffID` (`staffID`),
  CONSTRAINT `fine_ibfk_1` FOREIGN KEY (`memberID`) REFERENCES `member` (`memberID`),
  CONSTRAINT `fine_ibfk_2` FOREIGN KEY (`staffID`) REFERENCES `staff` (`staffID`)
) ENGINE=InnoDB AUTO_INCREMENT=9 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `library` (
  `libID` int NOT NULL AUTO_INCREMENT,
  `name` varchar(255) NOT NULL,
  `address` varchar(255) NOT NULL,
  `email` varchar(255) NOT NULL,
  `phone` varchar(255) NOT NULL,
  PRIMARY KEY (`libID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `loan` (
  `loanID` int NOT NULL AUTO_INCREMENT,
  `issueDate` date NOT NULL,
  `dueDate` date NOT NULL,
  `returnDate` date DEFAULT NULL,
  `memberID` int NOT NULL,
  PRIMARY KEY (`loanID`),
  KEY `memberID` (`memberID`),
  CONSTRAINT `loan_ibfk_1` FOREIGN KEY (`memberID`) REFERENCES `member` (`memberID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `loanbook` (
  `loanID` int NOT NULL,
  `bookID` int NOT NULL,
  PRIMARY KEY (`loanID`,`bookID`),
  KEY `bookID` (`bookID`),
  CONSTRAINT `loanbook_ibfk_1` FOREIGN KEY (`bookID`) REFERENCES `book` (`bookID`),
  CONSTRAINT `loanbook_ibfk_2` FOREIGN KEY (`loanID`) REFERENCES `loan` (`loanID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `member` (
  `memberID` int NOT NULL AUTO_INCREMENT,
  `userID` int NOT NULL,
  `name` varchar(255) NOT NULL,
  `phone` varchar(255) NOT NULL,
  `email` varchar(255) NOT NULL,
  `address` varchar(255) NOT NULL,
  `dateJoined` date NOT NULL,
  `_status` enum('active','suspended','deactivated') DEFAULT 'active',
  PRIMARY KEY (`memberID`),
  UNIQUE KEY `email` (`email`),
  UNIQUE KEY `uq_userID` (`userID`),
  CONSTRAINT `member_ibfk_1` FOREIGN KEY (`userID`) REFERENCES `users` (`userID`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `payments` (
  `paymentID` int NOT NULL AUTO_INCREMENT,
  `fineID` int NOT NULL,
  `amountPaid` decimal(50,2) NOT NULL DEFAULT '0.00',
  `paymentChange` decimal(50,2) NOT NULL DEFAULT '0.00',
  `datePaid` date DEFAULT NULL,
  PRIMARY KEY (`paymentID`),
  KEY `fineID` (`fineID`),
  CONSTRAINT `payments_ibfk_1` FOREIGN KEY (`fineID`) REFERENCES `fine` (`fineID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `publisher` (
  `pubID` int NOT NULL AUTO_INCREMENT,
  `name` varchar(500) NOT NULL,
  `address` varchar(255) NOT NULL,
  `phone` varchar(255) NOT NULL,
  `email` varchar(255) NOT NULL,
  PRIMARY KEY (`pubID`),
  UNIQUE KEY `email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `reservation` (
  `resID` int NOT NULL AUTO_INCREMENT,
  `memberID` int NOT NULL,
  `dateReserved` date NOT NULL,
  `_status` enum('pending','cancelled','claimed') DEFAULT NULL,
  PRIMARY KEY (`resID`),
  KEY `memberID` (`memberID`),
  CONSTRAINT `reservation_ibfk_1` FOREIGN KEY (`memberID`) REFERENCES `member` (`memberID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `reservationbook` (
  `resID` int NOT NULL,
  `bookID` int NOT NULL,
  PRIMARY KEY (`resID`,`bookID`),
  KEY `bookID` (`bookID`),
  CONSTRAINT `reservationbook_ibfk_1` FOREIGN KEY (`bookID`) REFERENCES `book` (`bookID`),
  CONSTRAINT `reservationbook_ibfk_2` FOREIGN KEY (`resID`) REFERENCES `reservation` (`resID`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `staff` (
  `staffID` int NOT NULL AUTO_INCREMENT,
  `userID` int NOT NULL,
  `name` varchar(255) NOT NULL,
  `phone` varchar(255) NOT NULL,
  `email` varchar(255) NOT NULL,
  `dateHired` date NOT NULL,
  `address` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`staffID`),
  UNIQUE KEY `email` (`email`),
  KEY `userID` (`userID`),
  CONSTRAINT `staff_ibfk_1` FOREIGN KEY (`userID`) REFERENCES `users` (`userID`)
) ENGINE=InnoDB AUTO_INCREMENT=1003 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE `users` (
  `userID` int NOT NULL AUTO_INCREMENT,
  `userName` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL DEFAULT 'user1234',
  `type` enum('member','admin','librarian') NOT NULL,
  PRIMARY KEY (`userID`),
  UNIQUE KEY `userName` (`userName`)
) ENGINE=InnoDB AUTO_INCREMENT=12 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
SET FOREIGN_KEY_CHECKS=1;
CREATE TABLE sqa_fixture (version INT PRIMARY KEY);
INSERT INTO sqa_fixture VALUES(1);
ALTER TABLE loan ADD status VARCHAR(20) NOT NULL DEFAULT 'pending';
ALTER TABLE book ALTER COLUMN libID SET DEFAULT 1;
CREATE VIEW MemberUser AS SELECT m.*,u.userName,u.password,u.type FROM member m JOIN users u USING(userID);
CREATE VIEW StaffUser AS SELECT s.*,u.userName,u.password,u.type FROM staff s JOIN users u USING(userID);
CREATE VIEW LoanMember AS SELECT l.*,m.name FROM loan l JOIN member m USING(memberID);
CREATE VIEW LoanedBooks AS SELECT lb.loanID,b.* FROM loanbook lb JOIN book b USING(bookID);
CREATE VIEW FineMember AS SELECT f.*,m.name FROM fine f JOIN member m USING(memberID);
CREATE VIEW completebookinfo AS SELECT ba.bookID,a.authorID,a.name AS authorName,a.bio FROM bookauthor ba JOIN author a USING(authorID);
DELIMITER $$
CREATE PROCEDURE addMember(IN n VARCHAR(255),IN u VARCHAR(255),IN p VARCHAR(255),IN ph VARCHAR(255),IN em VARCHAR(255),IN ad VARCHAR(255),IN dt DATE)
BEGIN
 INSERT INTO users(userName,password,type) VALUES(u,p,'member');
 INSERT INTO member(userID,name,phone,email,address,dateJoined) VALUES(LAST_INSERT_ID(),n,ph,em,ad,dt);
END$$
CREATE PROCEDURE updateUserTypeMember(IN u VARCHAR(255),IN p VARCHAR(255),IN mid INT)
UPDATE users JOIN member USING(userID) SET users.userName=u,users.password=p WHERE member.memberID=mid$$
CREATE PROCEDURE deleteMember(IN mid INT)
BEGIN
 DECLARE uid INT;
 SELECT userID INTO uid FROM member WHERE memberID=mid;
 DELETE FROM member WHERE memberID=mid;
 DELETE FROM users WHERE userID=uid;
END$$
CREATE PROCEDURE addStaff(IN n VARCHAR(255),IN u VARCHAR(255),IN p VARCHAR(255),IN ph VARCHAR(255),IN em VARCHAR(255),IN ad VARCHAR(255),IN dt DATE,IN r VARCHAR(20))
BEGIN
 INSERT INTO users(userName,password,type) VALUES(u,p,r);
 INSERT INTO staff(userID,name,phone,email,address,dateHired) VALUES(LAST_INSERT_ID(),n,ph,em,ad,dt);
END$$
CREATE PROCEDURE updateUserTypeStaff(IN u VARCHAR(255),IN p VARCHAR(255),IN r VARCHAR(20),IN sid INT)
UPDATE users JOIN staff USING(userID) SET users.userName=u,users.password=p,users.type=r WHERE staff.staffID=sid$$
CREATE PROCEDURE addFine(IN sid INT,IN mid INT,IN amt DECIMAL(10,2),IN issued DATE,IN descr VARCHAR(500),IN dueDt DATE)
INSERT INTO fine(staffID,memberID,amount,dateIssued,_status,description,due_date) VALUES(sid,mid,amt,issued,'pending',descr,dueDt)$$
CREATE PROCEDURE deleteLoan(IN lid INT)
BEGIN
 DELETE FROM loanbook WHERE loanID=lid;
 DELETE FROM loan WHERE loanID=lid;
END$$
DELIMITER ;
