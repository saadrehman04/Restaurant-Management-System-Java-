CREATE DATABASE IF NOT EXISTS projDb;
USE projDb;

CREATE TABLE IF NOT EXISTS Restaurant(
    RestaurantID INT AUTO_INCREMENT,
    RestaurantName VARCHAR(100) NOT NULL,
    Location VARCHAR(255) NOT NULL,
    email VARCHAR(100) NOT NULL CHECK(email LIKE '_%@%_'),
    phone VARCHAR(20), 

    CONSTRAINT pk_restaurant
    PRIMARY KEY (RestaurantID)
);

CREATE TABLE IF NOT EXISTS User(
    UserID INT AUTO_INCREMENT,
    UserName VARCHAR(100) NOT NULL, 
    password VARCHAR(20) NOT NULL,
    email VARCHAR(100) NOT NULL CHECK(email LIKE '_%@%_'),
    first_name VARCHAR(25),
    last_name VARCHAR(25),
    dob DATE,		-- trigger check dob < current_date	

    CONSTRAINT pk_user
    PRIMARY KEY (userID)
);

CREATE TABLE IF NOT EXISTS Employee(
    employeeID INT AUTO_INCREMENT,
    userID INT UNIQUE,
    restaurantID INT,
    salary DECIMAL(10,8) CHECK(salary > 0),
    role VARCHAR(50) NOT NULL, -- eg. manager, chef, waiter	-- this way each can have only one role -- for multiple roles need another relation 

    CONSTRAINT pk_employee
    PRIMARY KEY (employeeID),
    CONSTRAINT fk_employee_user
    FOREIGN KEY (userID) REFERENCES User(userID)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
    CONSTRAINT fk_employee_restaurant
    FOREIGN KEY (restaurantID) REFERENCES Restaurant(restaurantID)
    ON DELETE SET NULL
    ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS Customer(
    CustomerID INT AUTO_INCREMENT,
    UserID INT UNIQUE,
    loyaltyPoints INT DEFAULT(0) CHECK(loyaltyPoints >= 0),

    CONSTRAINT pk_customer
    PRIMARY KEY (customerID),
    CONSTRAINT fk_customer_user
    FOREIGN KEY (userID) REFERENCES User(userID)
    ON DELETE CASCADE
    ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS Menu(
    MenuID INT AUTO_INCREMENT,
    MenuName VARCHAR(100) NOT NULL,
    RestaurantID INT NOT NULL,

    CONSTRAINT pk_menu
    PRIMARY KEY (menuID),
    CONSTRAINT fk_menu_restaurant
    FOREIGN KEY (restaurantID) REFERENCES Restaurant(restaurantID)
    ON DELETE CASCADE
    ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS Section(
    SectionID INT AUTO_INCREMENT,
    SectionName VARCHAR(100) NOT NULL, 

    CONSTRAINT pk_section
    PRIMARY KEY(sectionID)
);

CREATE TABLE IF NOT EXISTS Tag(
    TagID INT AUTO_INCREMENT,
    TagName VARCHAR(100), 

    CONSTRAINT pk_tag
    PRIMARY KEY(tagID)
);

CREATE TABLE IF NOT EXISTS MenuItem(
    ItemID INT AUTO_INCREMENT,
    MenuID INT NOT NULL,
    ItemName VARCHAR(100) NOT NULL,
    ItemPrice DECIMAL(10,2) NOT NULL CHECK(ItemPrice > 0),
    SectionID INT,

    CONSTRAINT pk_menuItem
    PRIMARY KEY (ItemID), 
    CONSTRAINT fk_menuItem_menu
    FOREIGN KEY (menuID) REFERENCES Menu(menuID)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
    CONSTRAINT fk_menu_item_section
    FOREIGN KEY (sectionID) REFERENCES Section(sectionID)
    ON DELETE SET NULL
    ON UPDATE CASCADE
);

create table menuItemTag(		-- relation for many to many relation of items and tag 
itemID int not null,
tagID int not null, 

CONSTRAINT pk_item_tag
PRIMARY KEY(itemID, tagID),

CONSTRAINT fk_menu_item_tag
FOREIGN KEY (tagID) REFERENCES Tag(tagID)
ON DELETE cascade 
ON UPDATE CASCADE,
CONSTRAINT fk_menu_item_id
FOREIGN KEY (itemID) REFERENCES MenuItem(itemID)
ON DELETE CASCADE
ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS tbl(		-- "tbl" used as "table" is a reserved word
    TableID INT AUTO_INCREMENT, 
    RestaurantID INT NOT NULL,
    Capacity INT NOT NULL CHECK (capacity > 0),
    available VARCHAR(3) CHECK(available IN('yes', 'no')) DEFAULT 'yes',

    CONSTRAINT pk_tbl
    PRIMARY KEY (tableID), 
    CONSTRAINT fk_tbl_restaurant
    FOREIGN KEY (restaurantID) REFERENCES Restaurant(restaurantID)
    ON DELETE CASCADE
    ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS reservation(
    reservationID INT AUTO_INCREMENT,
    TableID INT NOT NULL,
    reservationTime TIMESTAMP NOT NULL DEFAULT(CURRENT_TIMESTAMP()),
    status VARCHAR(100) NOT NULL DEFAULT('pending') CHECK(status IN('pending', 'confirmed', 'cancelled')),

    CONSTRAINT pk_reservation 
    PRIMARY KEY (reservationID),
    CONSTRAINT fk_reservation_table
    FOREIGN KEY (tableID) REFERENCES tbl(tableID)
    ON DELETE CASCADE
    ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS Odr(		-- odr used as order is keyword 
    OrderID INT AUTO_INCREMENT,
    Type VARCHAR(100) NOT NULL CHECK(type IN ('dine in', 'take away')), 
    OrderTime TIMESTAMP DEFAULT (CURRENT_TIMESTAMP()), --  trigger check (orderTime <= current_timestamp()
    UserID INT,
    restaurantID INT NOT NULL,
    reservationID INT, 

    CHECK (
        (Type = 'dine in' AND ReservationID IS NOT NULL)
        OR
        (Type = 'take away' AND ReservationID IS NULL)
    ), 

    CONSTRAINT pk_odr
    PRIMARY KEY (orderID),
    CONSTRAINT fk_odr_user
    FOREIGN KEY (userID) REFERENCES User(userID)
    ON DELETE set null
    ON UPDATE CASCADE,
    CONSTRAINT fk_odr_restaurant
    FOREIGN KEY (restaurantID) REFERENCES Restaurant(restaurantID) 
    ON DELETE CASCADE
    ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS payment(
    paymentID INT AUTO_INCREMENT,
    orderID INT UNIQUE NOT NULL, -- enforces one to one relation 
    amount DECIMAL(10,0) CHECK(amount > 0),
    paymentStatus VARCHAR(20) CHECK(paymentStatus IN('pending', 'paid')),
    paymentTime TIMESTAMP NOT NULL DEFAULT (CURRENT_TIMESTAMP()),

    CONSTRAINT pk_payment
    PRIMARY KEY (paymentID), 
    CONSTRAINT fk_payment_order
    FOREIGN KEY (orderID) REFERENCES Odr(orderID) 
    ON DELETE CASCADE
    ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS Deliveries(		-- omitted estimated time in this relation 
    deliveryID INT AUTO_INCREMENT,
    orderID INT NOT NULL,
    deliveryPersonID INT, 
    status VARCHAR(10) NOT NULL DEFAULT ('pending') CHECK (status IN('pending', 'delivered' , 'failed')),
    deliveryTime TIMESTAMP, 

    CHECK (
        (status = 'delivered' AND deliveryTime IS NOT NULL)
        OR
        ((status = 'pending' OR status = 'failed') AND deliveryTime IS NULL)
    ), 

    CONSTRAINT pk_deliveries
    PRIMARY KEY(deliveryID), 
    CONSTRAINT fk_deliveries_oder
    FOREIGN KEY (orderID) REFERENCES Odr(orderID)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
    CONSTRAINT fk_deliveries_employee
    FOREIGN KEY (deliveryPersonID) REFERENCES Employee(employeeID)
    ON DELETE set null
    ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS Notification(
    NotificationID INT AUTO_INCREMENT,
    UserID INT NOT NULL,
    message VARCHAR(255), 
    notificationTime TIMESTAMP NOT NULL DEFAULT (CURRENT_TIMESTAMP()), 
    status VARCHAR(10) CHECK(status IN('seen', 'unseen')),

    CONSTRAINT pk_notification
    PRIMARY KEY(notificationID),
    CONSTRAINT fk_notification_user
    FOREIGN KEY (userID) REFERENCES User(userID)
    ON DELETE CASCADE
    ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS Complaint(
    complaintID INT AUTO_INCREMENT,
    orderID	INT NOT NULL,			-- omitted customenr id as that is linked with order table
    message VARCHAR(255) NOT NULL,
    status VARCHAR(10) NOT NULL CHECK(status IN('pending','responded')),

    CONSTRAINT pk_complaint
    PRIMARY KEY(complaintID), 
    CONSTRAINT fk_complaint_order
    FOREIGN KEY (orderID) REFERENCES Odr(orderID) 
    ON DELETE CASCADE
    ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS Feedback(
    feedbackID INT AUTO_INCREMENT,
    customerID INT NOT NULL, 
    restaurantID INT NOT NULL,
    time TIMESTAMP NOT NULL DEFAULT (CURRENT_TIMESTAMP()),
    rating INT NOT NULL CHECK(rating >= 1 AND rating <= 5),
    comment VARCHAR(255),

    CONSTRAINT pk_feedback
    PRIMARY KEY(feedbackID),
    CONSTRAINT fk_feedback_customer
    FOREIGN KEY (customerID) REFERENCES Customer(customerID)
    ON DELETE CASCADE
    ON UPDATE CASCADE, 
    CONSTRAINT fk_feedback_restaurant
    FOREIGN KEY (restaurantID) REFERENCES Restaurant(restaurantID)
    ON DELETE CASCADE
    ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS ComplaintResponse(
    responseID INT AUTO_INCREMENT,
    complaintID INT UNIQUE NOT NULL, -- ensures 1 to 1 relation 
    responderID INT, 
    response VARCHAR(255) NOT NULL, 
    responseTime TIMESTAMP NOT NULL DEFAULT(CURRENT_TIMESTAMP()),

    CONSTRAINT pk_response 
    PRIMARY KEY (responseID),
    CONSTRAINT fk_response_complaint
    FOREIGN KEY (complaintID) REFERENCES Complaint(complaintID)
    ON DELETE CASCADE
    ON UPDATE CASCADE, 
    CONSTRAINT fk_response_emp
    FOREIGN KEY (responderID) REFERENCES Employee(employeeID)
    ON DELETE SET NUll
    ON UPDATE CASCADE
);

CREATE TABLE IF NOT EXISTS Discount(
    DiscountID INT AUTO_INCREMENT,
    RestaurantID INT NOT NULL,
    DiscountName VARCHAR(50) NOT NULL,
    StartDate DATE NOT NULL,
    EndDate DATE NOT NULL, 
    Description VARCHAR(255),

    CHECK(EndDate >= StartDate),

    CONSTRAINT pk_discount
    PRIMARY KEY (discountID),
    CONSTRAINT fk_discount_restaurant
    FOREIGN KEY (restaurantID) REFERENCES Restaurant(restaurantID) 
    ON DELETE CASCADE
    ON UPDATE CASCADE
);