CREATE TABLE IF NOT EXISTS users (
  user_id       INT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(100) NOT NULL,
  email         VARCHAR(120) NOT NULL UNIQUE,
  password_hash VARCHAR(200) NOT NULL,
  phone         VARCHAR(15)  NOT NULL,
  role          ENUM('Donor','NGO','Admin') NOT NULL,
  address       VARCHAR(255) NOT NULL,
  city          VARCHAR(60)  NOT NULL,
  area          VARCHAR(60)  NOT NULL,
  pincode       CHAR(6)      NOT NULL,
  status        ENUM('Active','Pending','Rejected','Blocked') NOT NULL DEFAULT 'Active',
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_users_location (city, area, pincode)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS donor_details (
  user_id       INT PRIMARY KEY,
  business_name VARCHAR(120) NOT NULL,
  business_type VARCHAR(40)  NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS ngo_details (
  user_id         INT PRIMARY KEY,
  ngo_name        VARCHAR(120) NOT NULL,
  registration_no VARCHAR(40)  NOT NULL,
  people_served   INT NOT NULL DEFAULT 0,
  verified        TINYINT(1) NOT NULL DEFAULT 0,
  FOREIGN KEY (user_id) REFERENCES users(user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS food_listings (
  listing_id     INT AUTO_INCREMENT PRIMARY KEY,
  donor_id       INT NOT NULL,
  food_name      VARCHAR(120) NOT NULL,
  food_type      ENUM('Veg','Non-Veg') NOT NULL,
  quantity       DECIMAL(8,2) NOT NULL,
  unit           ENUM('servings','kg') NOT NULL,
  prepared_at    DATETIME NOT NULL,
  expiry_time    DATETIME NOT NULL,
  pickup_address VARCHAR(255) NOT NULL,
  city           VARCHAR(60) NOT NULL,
  area           VARCHAR(60) NOT NULL,
  pincode        CHAR(6) NOT NULL,
  remarks        VARCHAR(255),
  status         ENUM('Available','Accepted','Confirmed','Completed','Expired','Cancelled') NOT NULL DEFAULT 'Available',
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (donor_id) REFERENCES users(user_id),
  INDEX idx_listing_search (status, expiry_time),
  INDEX idx_listing_loc (city, area, pincode)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS donations (
  donation_id  INT AUTO_INCREMENT PRIMARY KEY,
  listing_id   INT NOT NULL UNIQUE,
  ngo_id       INT NOT NULL,
  pickup_time  DATETIME NOT NULL,
  accepted_at  DATETIME NOT NULL,
  completed_at DATETIME NULL,
  status       ENUM('Accepted','Confirmed','Completed','Cancelled') NOT NULL DEFAULT 'Accepted',
  FOREIGN KEY (listing_id) REFERENCES food_listings(listing_id) ON DELETE CASCADE,
  FOREIGN KEY (ngo_id) REFERENCES users(user_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS safety_checklists (
  checklist_id         INT AUTO_INCREMENT PRIMARY KEY,
  donation_id          INT NOT NULL UNIQUE,
  cooked_today         TINYINT(1) NOT NULL DEFAULT 0,
  stored_properly      TINYINT(1) NOT NULL DEFAULT 0,
  clean_packing        TINYINT(1) NOT NULL DEFAULT 0,
  time_recorded        TINYINT(1) NOT NULL DEFAULT 0,
  quality_ok_at_pickup TINYINT(1) NULL,
  remarks              VARCHAR(255),
  FOREIGN KEY (donation_id) REFERENCES donations(donation_id) ON DELETE CASCADE
) ENGINE=InnoDB;
