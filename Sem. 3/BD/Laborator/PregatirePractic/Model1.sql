CREATE DATABASE Model1;
GO

USE Model1;
GO

CREATE TABLE Investors (
    investor_id INT IDENTITY(1,1),
    first_name NVARCHAR(50) NOT NULL,
    last_name NVARCHAR(50) NOT NULL,
    email NVARCHAR(255) NOT NULL,

    CONSTRAINT PK_Investors PRIMARY KEY (investor_id),
    CONSTRAINT UQ_Investors_Email UNIQUE (email)
);
GO

CREATE TABLE Companies (
    company_id INT IDENTITY(1,1),
    name NVARCHAR(100) NOT NULL,
    symbol NVARCHAR(10) NOT NULL,
    sector NVARCHAR(50) NOT NULL,

    CONSTRAINT PK_Companies PRIMARY KEY (company_id),
    CONSTRAINT UQ_Companies_Symbol UNIQUE (symbol)
);
GO

CREATE TABLE Brokers (
    broker_id INT IDENTITY(1,1),
    name NVARCHAR(100) NOT NULL,
    commission DECIMAL(5, 2) NOT NULL,

    CONSTRAINT PK_Brokers PRIMARY KEY (broker_id),
    CONSTRAINT CK_Brokers_Commission CHECK (commission BETWEEN 0 AND 100)
);
GO

CREATE TABLE Portfolios (
    investor_id INT NOT NULL,
    company_id INT NOT NULL,
    quantity INT NOT NULL,

    CONSTRAINT PK_Portfolios PRIMARY KEY (investor_id, company_id),
    CONSTRAINT FK_Portfolios_Investors FOREIGN KEY (investor_id) REFERENCES Investors(investor_id),
    CONSTRAINT FK_Portfolios_Companies FOREIGN KEY (company_id) REFERENCES Companies(company_id),
    CONSTRAINT CK_Portfolios_Quantity CHECK (quantity >= 0)
);
GO

CREATE TABLE Transactions (
    transaction_id INT IDENTITY(1,1),
    investor_id INT NOT NULL,
    company_id INT NOT NULL,
    broker_id INT NOT NULL,
    transaction_at DATETIME2 NOT NULL DEFAULT GETDATE(),
    transaction_type NVARCHAR(10) NOT NULL CHECK (transaction_type IN ('buy', 'sell')),
    quantity INT NOT NULL,
    price_per_share DECIMAL(18, 2) NOT NULL,

    CONSTRAINT PK_Transactions PRIMARY KEY (transaction_id),
    CONSTRAINT FK_Transactions_Investors FOREIGN KEY (investor_id) REFERENCES Investors(investor_id),
    CONSTRAINT FK_Transactions_Companies FOREIGN KEY (company_id) REFERENCES Companies(company_id),
    CONSTRAINT FK_Transactions_Brokers FOREIGN KEY (broker_id) REFERENCES Brokers(broker_id),
    CONSTRAINT CK_Transactions_Quantity CHECK (quantity > 0),
    CONSTRAINT CK_Transactions_Price CHECK (price_per_share > 0)
);
GO

INSERT INTO Investors (last_name, first_name, email)
VALUES
    (N'Pop', N'Ana', N'ana.pop@example.com'),
    (N'Ionescu', N'Mihai', N'mihai.ionescu@example.com'),
    (N'Marin', N'Elena', N'elena.marin@example.com'),
    (N'Dobre', N'Andrei', N'andrei.dobre@example.com'),
    (N'Stan', N'Ioana', N'ioana.stan@example.com');

INSERT INTO Companies (name, symbol, sector)
VALUES
    (N'Apple', 'AAPL', N'Technology'),
    (N'Microsoft', 'MSFT', N'Technology'),
    (N'Tesla', 'TSLA', N'Automotive'),
    (N'Visa', 'V', N'Financial Services'),
    (N'Coca-Cola', 'KO', N'Beverages');

INSERT INTO Brokers (name, commission)
VALUES
    (N'Alpha Broker', 0.50),
    (N'Beta Broker', 0.75),
    (N'Capital Broker', 1.00),
    (N'Delta Broker', 0.25),
    (N'Prime Broker', 0.40);

INSERT INTO Transactions
    (investor_id, company_id, broker_id, transaction_type,
     transaction_at, quantity, price_per_share)
VALUES
    (1, 1, 1, 'buy',  '2026-12-01T10:00:00', 10, 190.00),
    (1, 2, 2, 'buy',  '2026-12-01T11:00:00',  5, 420.00),
    (2, 1, 3, 'buy',  '2026-12-02T10:00:00',  4, 192.00),
    (3, 3, 4, 'buy',  '2026-12-02T11:00:00',  8, 250.00),
    (4, 4, 5, 'buy',  '2026-12-03T10:00:00',  6, 285.00),
    (1, 1, 1, 'sell', '2026-12-04T10:00:00',  3, 195.00);

INSERT INTO Portfolios (investor_id, company_id, quantity)
VALUES
    (1, 1, 7),
    (1, 2, 5),
    (2, 1, 4),
    (3, 3, 8),
    (4, 4, 6);
GO

CREATE OR ALTER PROCEDURE SellShares
    @investor_id INT,
    @company_id INT,
    @quantity INT
AS
BEGIN
    DECLARE @investor_name NVARCHAR(101);
    DECLARE @symbol NVARCHAR(10);
    DECLARE @broker_id INT;
    DECLARE @price_per_share DECIMAL(18, 2);

    SELECT @investor_name = i.last_name + ' ' + i.first_name
    FROM Investors i
    WHERE i.investor_id = @investor_id;

    SELECT @symbol = c.symbol
    FROM Companies c
    WHERE c.company_id = @company_id;

    IF @investor_name IS NULL OR @symbol IS NULL
    BEGIN
        PRINT 'Invalid investor or company ID.';
        RETURN 1;
    END;

    IF @quantity IS NULL OR @quantity <= 0
    BEGIN
        PRINT 'Quantity must be a positive integer.';
        RETURN 1;
    END;

    IF NOT EXISTS(
        SELECT *
        FROM Portfolios p
        WHERE p.investor_id = @investor_id
          AND p.company_id = @company_id
          AND p.quantity >= @quantity
    )
    BEGIN
        PRINT 'Investor ' + @investor_name + ' does not have enough shares ' + @symbol +' to sell.';
        RETURN 1;
    END;

    SELECT TOP(1)
        @broker_id = t.broker_id,
        @price_per_share = t.price_per_share
    FROM Transactions t
    WHERE t.investor_id = @investor_id
        AND t.company_id = @company_id
        AND t.transaction_type = 'buy'
    ORDER BY t.transaction_at DESC, transaction_id DESC;

    IF @broker_id IS NULL OR @price_per_share IS NULL
    BEGIN
        PRINT 'No broker found';
        RETURN 1;
    END;

    UPDATE Portfolios
    SET quantity = quantity - @quantity
    WHERE investor_id = @investor_id
        AND company_id = @company_id;

    INSERT INTO Transactions (investor_id, company_id, broker_id, transaction_type, quantity, price_per_share)
    VALUES (@investor_id, @company_id, @broker_id, 'sell', @quantity, @price_per_share);

    RETURN 0;

END;
GO

DECLARE @result INT;

EXEC @result = SellShares 1, 1, 10;
SELECT @result AS return_code;

EXEC @result = SellShares 1, 1, 3;
SELECT @result AS return_code;

SELECT *
FROM Portfolios
WHERE investor_id = 1 AND company_id = 1;

SELECT *
FROM Transactions
WHERE investor_id = 1 AND company_id = 1
ORDER BY transaction_id DESC;
GO

CREATE VIEW CompanyTransactions AS
SELECT
    c.company_id,
    c.name,
    c.symbol,
    COUNT(t.transaction_id) AS transaction_count
FROM Companies C
LEFT JOIN Transactions t ON c.company_id = t.company_id
GROUP BY c.company_id, c.name, c.symbol;
GO

SELECT *
FROM CompanyTransactions
ORDER BY company_id;
