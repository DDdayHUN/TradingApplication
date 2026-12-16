TRUNCATE TABLE app_portfolio, app_user CASCADE;

-- Portfolio
INSERT INTO app_portfolio (id) VALUES ('844c5ccc-e051-4062-8114-c1f209e8e76d');

-- User
INSERT INTO app_user (id, user_name, portfolio_fk) VALUES ('aa7f8d07-ad09-409c-806d-64c765689c24', 'testUserName', '844c5ccc-e051-4062-8114-c1f209e8e76d');

-- IBKR User
INSERT INTO app_infrastructure_ibkr_user (id, account_id) VALUES ('aa7f8d07-ad09-409c-806d-64c765689c24', 'testAccountId');

-- Trader
Insert INTO app_trader (id, portfolio_fk, security_isin, security_ticker, security_currency, capital, algorithm_type, algorithm_state)
VALUES ('f4c763f8-a65b-4be8-b807-794c987df2f3', '844c5ccc-e051-4062-8114-c1f209e8e76d', 'US67066G1040', 'NVDA', 'USD', 20000.0, 'TACPP46',
        '{"m_EmaHistory": [212.15420915347673, 212.55906609389217, 212.73369744775, 212.3258139306605, 212.37000124511394, 212.1023337846206, 213.52259198149102, 213.86661443674254, 214.47267072818215, 214.72033481725722, 215.57841162364292, 216.72534296440904, 217.94145031343646, 218.62656316225048, 219.0623299810409, 218.99848185643276, 218.9340738045873, 218.20915861452184, 217.66014402856035, 217.31831219837164, 217.53485673706726], "algorithmType": "TACPP46", "m_LastInputArr": [], "m_TrailingHigh": {}, "m_SlidingWindow": 21, "m_MarkedForSelling": {}}');

-- Security Holding
INSERT INTO app_security_holding (id, time_stamp, trader_fk, entry_price, amount)
VALUES ('5c370de3-4821-4cce-93d2-31f24b1184bc',current_timestamp, 'f4c763f8-a65b-4be8-b807-794c987df2f3', 151.25, 10);

INSERT INTO app_security_holding (id, time_stamp, trader_fk, entry_price, amount)
VALUES ('5c320de3-4821-4cce-93d2-31f24b1184bc',current_timestamp - interval '3 days', 'f4c763f8-a65b-4be8-b807-794c987df2f3', 149.25, 5);

INSERT INTO app_security_holding (id, time_stamp, trader_fk, entry_price, amount)
VALUES ('5c310de3-4821-4cce-93d2-31f24b1184bc',current_timestamp - interval '4 days', 'f4c763f8-a65b-4be8-b807-794c987df2f3', 155.25, 7)



