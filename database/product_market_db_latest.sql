--
-- PostgreSQL database dump
--

\restrict KbZA4ojiQ7MS8MNoqVMD4KnhOTrrVGWVNHMS8zuwL1TEu57BM8wTtpe8nOIbgWc

-- Dumped from database version 16.13
-- Dumped by pg_dump version 16.13

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

ALTER TABLE IF EXISTS ONLY public.product_stock_additions DROP CONSTRAINT IF EXISTS product_stock_additions_product_id_fkey;
ALTER TABLE IF EXISTS ONLY public.product_sizes DROP CONSTRAINT IF EXISTS product_sizes_product_id_fkey;
ALTER TABLE IF EXISTS ONLY public.product_sales_history DROP CONSTRAINT IF EXISTS product_sales_history_product_id_fkey;
DROP INDEX IF EXISTS public.idx_sales_period;
DROP INDEX IF EXISTS public.idx_psh_prod_date;
DROP INDEX IF EXISTS public.idx_psh_order_id;
DROP INDEX IF EXISTS public.idx_psa_prod_date;
DROP INDEX IF EXISTS public.idx_psa_date;
DROP INDEX IF EXISTS public.idx_products_status;
DROP INDEX IF EXISTS public.idx_products_category;
DROP INDEX IF EXISTS public.idx_product_sizes_pid;
DROP INDEX IF EXISTS public.idx_order_payments_oid;
DROP INDEX IF EXISTS public.idx_order_payments_date;
ALTER TABLE IF EXISTS ONLY public.transactions DROP CONSTRAINT IF EXISTS transactions_pkey;
ALTER TABLE IF EXISTS ONLY public.system_settings DROP CONSTRAINT IF EXISTS system_settings_setting_key_key;
ALTER TABLE IF EXISTS ONLY public.system_settings DROP CONSTRAINT IF EXISTS system_settings_pkey;
ALTER TABLE IF EXISTS ONLY public.sales_performance DROP CONSTRAINT IF EXISTS sales_performance_pkey;
ALTER TABLE IF EXISTS ONLY public.products DROP CONSTRAINT IF EXISTS products_pkey;
ALTER TABLE IF EXISTS ONLY public.product_stock_additions DROP CONSTRAINT IF EXISTS product_stock_additions_pkey;
ALTER TABLE IF EXISTS ONLY public.product_sizes DROP CONSTRAINT IF EXISTS product_sizes_product_id_size_name_key;
ALTER TABLE IF EXISTS ONLY public.product_sizes DROP CONSTRAINT IF EXISTS product_sizes_pkey;
ALTER TABLE IF EXISTS ONLY public.product_sales_history DROP CONSTRAINT IF EXISTS product_sales_history_pkey;
ALTER TABLE IF EXISTS ONLY public.orders DROP CONSTRAINT IF EXISTS orders_pkey;
ALTER TABLE IF EXISTS ONLY public.order_payments DROP CONSTRAINT IF EXISTS order_payments_pkey;
ALTER TABLE IF EXISTS ONLY public.market_highlights DROP CONSTRAINT IF EXISTS market_highlights_pkey;
ALTER TABLE IF EXISTS ONLY public.low_stock_alerts DROP CONSTRAINT IF EXISTS low_stock_alerts_pkey;
ALTER TABLE IF EXISTS ONLY public.dashboard_metrics DROP CONSTRAINT IF EXISTS dashboard_metrics_pkey;
ALTER TABLE IF EXISTS ONLY public.categories DROP CONSTRAINT IF EXISTS categories_pkey;
ALTER TABLE IF EXISTS ONLY public.categories DROP CONSTRAINT IF EXISTS categories_name_key;
ALTER TABLE IF EXISTS public.system_settings ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.sales_performance ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.product_stock_additions ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.product_sizes ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.product_sales_history ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.order_payments ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.market_highlights ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.low_stock_alerts ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.dashboard_metrics ALTER COLUMN id DROP DEFAULT;
ALTER TABLE IF EXISTS public.categories ALTER COLUMN id DROP DEFAULT;
DROP TABLE IF EXISTS public.transactions;
DROP SEQUENCE IF EXISTS public.system_settings_id_seq;
DROP TABLE IF EXISTS public.system_settings;
DROP SEQUENCE IF EXISTS public.sales_performance_id_seq;
DROP TABLE IF EXISTS public.sales_performance;
DROP TABLE IF EXISTS public.products;
DROP SEQUENCE IF EXISTS public.product_stock_additions_id_seq;
DROP TABLE IF EXISTS public.product_stock_additions;
DROP SEQUENCE IF EXISTS public.product_sizes_id_seq;
DROP TABLE IF EXISTS public.product_sizes;
DROP SEQUENCE IF EXISTS public.product_sales_history_id_seq;
DROP TABLE IF EXISTS public.product_sales_history;
DROP TABLE IF EXISTS public.orders;
DROP SEQUENCE IF EXISTS public.order_payments_id_seq;
DROP TABLE IF EXISTS public.order_payments;
DROP SEQUENCE IF EXISTS public.market_highlights_id_seq;
DROP TABLE IF EXISTS public.market_highlights;
DROP SEQUENCE IF EXISTS public.low_stock_alerts_id_seq;
DROP TABLE IF EXISTS public.low_stock_alerts;
DROP SEQUENCE IF EXISTS public.dashboard_metrics_id_seq;
DROP TABLE IF EXISTS public.dashboard_metrics;
DROP SEQUENCE IF EXISTS public.categories_id_seq;
DROP TABLE IF EXISTS public.categories;
SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: categories; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.categories (
    id integer NOT NULL,
    name character varying(100) NOT NULL,
    share_percentage integer DEFAULT 0 NOT NULL,
    revenue_display character varying(50) NOT NULL,
    trend_rate numeric(6,2) DEFAULT 0.00 NOT NULL,
    color_hex character varying(20) NOT NULL
);


ALTER TABLE public.categories OWNER TO postgres;

--
-- Name: categories_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.categories_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.categories_id_seq OWNER TO postgres;

--
-- Name: categories_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.categories_id_seq OWNED BY public.categories.id;


--
-- Name: dashboard_metrics; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.dashboard_metrics (
    id integer NOT NULL,
    metric_date date DEFAULT CURRENT_DATE NOT NULL,
    total_products integer NOT NULL,
    total_products_growth numeric(5,2) DEFAULT 0.00 NOT NULL,
    new_products_today integer DEFAULT 0 NOT NULL,
    total_inventory integer NOT NULL,
    total_inventory_growth numeric(5,2) DEFAULT 0.00 NOT NULL,
    new_inventory_units integer DEFAULT 0 NOT NULL,
    today_sales numeric(14,2) DEFAULT 0.00 NOT NULL,
    today_sales_growth numeric(5,2) DEFAULT 0.00 NOT NULL,
    yesterday_sales numeric(14,2) DEFAULT 0.00 NOT NULL,
    today_orders integer DEFAULT 0 NOT NULL,
    today_orders_growth numeric(5,2) DEFAULT 0.00 NOT NULL,
    yesterday_orders integer DEFAULT 0 NOT NULL,
    today_profit numeric(14,2) DEFAULT 0.00 NOT NULL,
    today_profit_growth numeric(5,2) DEFAULT 0.00 NOT NULL,
    yesterday_profit numeric(14,2) DEFAULT 0.00 NOT NULL,
    recorded_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);


ALTER TABLE public.dashboard_metrics OWNER TO postgres;

--
-- Name: dashboard_metrics_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.dashboard_metrics_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.dashboard_metrics_id_seq OWNER TO postgres;

--
-- Name: dashboard_metrics_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.dashboard_metrics_id_seq OWNED BY public.dashboard_metrics.id;


--
-- Name: low_stock_alerts; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.low_stock_alerts (
    id integer NOT NULL,
    product_name character varying(150) NOT NULL,
    remaining_units integer NOT NULL,
    threshold integer DEFAULT 20 NOT NULL,
    icon character varying(50) DEFAULT 'box'::character varying,
    alert_level character varying(20) DEFAULT 'CRITICAL'::character varying
);


ALTER TABLE public.low_stock_alerts OWNER TO postgres;

--
-- Name: low_stock_alerts_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.low_stock_alerts_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.low_stock_alerts_id_seq OWNER TO postgres;

--
-- Name: low_stock_alerts_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.low_stock_alerts_id_seq OWNED BY public.low_stock_alerts.id;


--
-- Name: market_highlights; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.market_highlights (
    id integer NOT NULL,
    section_type character varying(50) NOT NULL,
    product_name character varying(150) NOT NULL,
    change_value character varying(50),
    badge_label character varying(50),
    is_positive boolean DEFAULT true,
    icon character varying(50) DEFAULT 'box'::character varying
);


ALTER TABLE public.market_highlights OWNER TO postgres;

--
-- Name: market_highlights_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.market_highlights_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.market_highlights_id_seq OWNER TO postgres;

--
-- Name: market_highlights_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.market_highlights_id_seq OWNED BY public.market_highlights.id;


--
-- Name: order_payments; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.order_payments (
    id integer NOT NULL,
    order_id character varying(50) NOT NULL,
    customer_name character varying(100),
    payment_date date DEFAULT CURRENT_DATE NOT NULL,
    amount numeric(12,2) NOT NULL,
    payment_method character varying(50) DEFAULT 'Cash'::character varying,
    note character varying(255),
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);


ALTER TABLE public.order_payments OWNER TO postgres;

--
-- Name: order_payments_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.order_payments_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.order_payments_id_seq OWNER TO postgres;

--
-- Name: order_payments_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.order_payments_id_seq OWNED BY public.order_payments.id;


--
-- Name: orders; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.orders (
    id character varying(50) NOT NULL,
    customer_name character varying(150) NOT NULL,
    items_summary text NOT NULL,
    total_amount numeric(12,2) NOT NULL,
    delivery_address character varying(255) NOT NULL,
    fulfillment_status character varying(50) DEFAULT 'Processing'::character varying NOT NULL,
    order_timestamp character varying(100) NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    paid_amount numeric(12,2) DEFAULT 0.0,
    balance_amount numeric(12,2) DEFAULT 0.0,
    payment_status character varying(50) DEFAULT 'Unpaid'::character varying,
    product_id character varying(50),
    order_date date DEFAULT CURRENT_DATE,
    billing_type character varying(50) DEFAULT 'With Bill'::character varying,
    payment_method character varying(50) DEFAULT 'Cash'::character varying,
    payment_note text DEFAULT ''::text
);


ALTER TABLE public.orders OWNER TO postgres;

--
-- Name: product_sales_history; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.product_sales_history (
    id integer NOT NULL,
    product_id character varying(50) NOT NULL,
    sale_date date DEFAULT CURRENT_DATE NOT NULL,
    size_name character varying(50),
    quantity integer NOT NULL,
    unit_price numeric(12,2) NOT NULL,
    total_amount numeric(14,2) NOT NULL,
    stock_before integer NOT NULL,
    stock_after integer NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    order_id character varying(50)
);


ALTER TABLE public.product_sales_history OWNER TO postgres;

--
-- Name: product_sales_history_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.product_sales_history_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.product_sales_history_id_seq OWNER TO postgres;

--
-- Name: product_sales_history_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.product_sales_history_id_seq OWNED BY public.product_sales_history.id;


--
-- Name: product_sizes; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.product_sizes (
    id integer NOT NULL,
    product_id character varying(50) NOT NULL,
    size_name character varying(50) NOT NULL,
    stock integer DEFAULT 0 NOT NULL,
    sold integer DEFAULT 0 NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);


ALTER TABLE public.product_sizes OWNER TO postgres;

--
-- Name: product_sizes_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.product_sizes_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.product_sizes_id_seq OWNER TO postgres;

--
-- Name: product_sizes_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.product_sizes_id_seq OWNED BY public.product_sizes.id;


--
-- Name: product_stock_additions; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.product_stock_additions (
    id integer NOT NULL,
    product_id character varying(50) NOT NULL,
    product_name character varying(100) NOT NULL,
    addition_date date DEFAULT CURRENT_DATE NOT NULL,
    quantity integer NOT NULL,
    size_breakdown character varying(255) DEFAULT 'All Sizes'::character varying,
    stock_before integer DEFAULT 0 NOT NULL,
    stock_after integer DEFAULT 0 NOT NULL,
    cost_price numeric(12,2) DEFAULT 0.0,
    supplier character varying(100) DEFAULT 'Main Warehouse'::character varying,
    note character varying(255) DEFAULT 'Stock Replenishment'::character varying,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);


ALTER TABLE public.product_stock_additions OWNER TO postgres;

--
-- Name: product_stock_additions_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.product_stock_additions_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.product_stock_additions_id_seq OWNER TO postgres;

--
-- Name: product_stock_additions_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.product_stock_additions_id_seq OWNED BY public.product_stock_additions.id;


--
-- Name: products; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.products (
    id character varying(50) NOT NULL,
    name character varying(150) NOT NULL,
    category character varying(100) NOT NULL,
    price numeric(12,2) DEFAULT 0.00 NOT NULL,
    stock integer DEFAULT 0 NOT NULL,
    today_sold integer DEFAULT 0 NOT NULL,
    revenue numeric(14,2) DEFAULT 0.00 NOT NULL,
    status character varying(50) DEFAULT 'Growing'::character varying NOT NULL,
    trend_rate numeric(6,2) DEFAULT 0.00 NOT NULL,
    change_7d numeric(6,2) DEFAULT 0.00 NOT NULL,
    change_30d numeric(6,2) DEFAULT 0.00 NOT NULL,
    is_newly_listed boolean DEFAULT false NOT NULL,
    is_trending boolean DEFAULT false NOT NULL,
    is_declining boolean DEFAULT false NOT NULL,
    icon character varying(50) DEFAULT 'box'::character varying,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    updated_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP,
    initial_stock integer DEFAULT 0,
    profit_margin numeric(6,2) DEFAULT 25.0,
    cost_price numeric(12,2) DEFAULT 0.0,
    est_profit_amount numeric(12,2) DEFAULT 0.0
);


ALTER TABLE public.products OWNER TO postgres;

--
-- Name: sales_performance; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.sales_performance (
    id integer NOT NULL,
    period_type character varying(20) DEFAULT 'Today'::character varying NOT NULL,
    point_label character varying(50) NOT NULL,
    sales_volume numeric(10,2) DEFAULT 0.00 NOT NULL,
    orders_volume integer DEFAULT 0 NOT NULL,
    sort_order integer DEFAULT 0 NOT NULL
);


ALTER TABLE public.sales_performance OWNER TO postgres;

--
-- Name: sales_performance_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.sales_performance_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.sales_performance_id_seq OWNER TO postgres;

--
-- Name: sales_performance_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.sales_performance_id_seq OWNED BY public.sales_performance.id;


--
-- Name: system_settings; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.system_settings (
    id integer NOT NULL,
    setting_key character varying(100) NOT NULL,
    setting_value text NOT NULL,
    description character varying(255)
);


ALTER TABLE public.system_settings OWNER TO postgres;

--
-- Name: system_settings_id_seq; Type: SEQUENCE; Schema: public; Owner: postgres
--

CREATE SEQUENCE public.system_settings_id_seq
    AS integer
    START WITH 1
    INCREMENT BY 1
    NO MINVALUE
    NO MAXVALUE
    CACHE 1;


ALTER SEQUENCE public.system_settings_id_seq OWNER TO postgres;

--
-- Name: system_settings_id_seq; Type: SEQUENCE OWNED BY; Schema: public; Owner: postgres
--

ALTER SEQUENCE public.system_settings_id_seq OWNED BY public.system_settings.id;


--
-- Name: transactions; Type: TABLE; Schema: public; Owner: postgres
--

CREATE TABLE public.transactions (
    id character varying(50) NOT NULL,
    customer_name character varying(150) NOT NULL,
    purchased_items text NOT NULL,
    amount numeric(12,2) NOT NULL,
    payment_method character varying(100) NOT NULL,
    payment_status character varying(50) DEFAULT 'Completed'::character varying NOT NULL,
    timestamp_text character varying(100) NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP
);


ALTER TABLE public.transactions OWNER TO postgres;

--
-- Name: categories id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.categories ALTER COLUMN id SET DEFAULT nextval('public.categories_id_seq'::regclass);


--
-- Name: dashboard_metrics id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.dashboard_metrics ALTER COLUMN id SET DEFAULT nextval('public.dashboard_metrics_id_seq'::regclass);


--
-- Name: low_stock_alerts id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.low_stock_alerts ALTER COLUMN id SET DEFAULT nextval('public.low_stock_alerts_id_seq'::regclass);


--
-- Name: market_highlights id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.market_highlights ALTER COLUMN id SET DEFAULT nextval('public.market_highlights_id_seq'::regclass);


--
-- Name: order_payments id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.order_payments ALTER COLUMN id SET DEFAULT nextval('public.order_payments_id_seq'::regclass);


--
-- Name: product_sales_history id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.product_sales_history ALTER COLUMN id SET DEFAULT nextval('public.product_sales_history_id_seq'::regclass);


--
-- Name: product_sizes id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.product_sizes ALTER COLUMN id SET DEFAULT nextval('public.product_sizes_id_seq'::regclass);


--
-- Name: product_stock_additions id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.product_stock_additions ALTER COLUMN id SET DEFAULT nextval('public.product_stock_additions_id_seq'::regclass);


--
-- Name: sales_performance id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.sales_performance ALTER COLUMN id SET DEFAULT nextval('public.sales_performance_id_seq'::regclass);


--
-- Name: system_settings id; Type: DEFAULT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.system_settings ALTER COLUMN id SET DEFAULT nextval('public.system_settings_id_seq'::regclass);


--
-- Data for Name: categories; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.categories (id, name, share_percentage, revenue_display, trend_rate, color_hex) VALUES (22, 'BRA', 100, '₹ 0.50L', 5.00, '#3B82F6');


--
-- Data for Name: dashboard_metrics; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.dashboard_metrics (id, metric_date, total_products, total_products_growth, new_products_today, total_inventory, total_inventory_growth, new_inventory_units, today_sales, today_sales_growth, yesterday_sales, today_orders, today_orders_growth, yesterday_orders, today_profit, today_profit_growth, yesterday_profit, recorded_at) VALUES (1, '2026-09-19', 2, 12.00, 27, 95, 8.50, 4122, 926989.60, 16.80, 415230.00, 1288, 14.30, 1091, 222622.82, 18.70, 104620.00, '2026-09-19 14:28:53.006748');
INSERT INTO public.dashboard_metrics (id, metric_date, total_products, total_products_growth, new_products_today, total_inventory, total_inventory_growth, new_inventory_units, today_sales, today_sales_growth, yesterday_sales, today_orders, today_orders_growth, yesterday_orders, today_profit, today_profit_growth, yesterday_profit, recorded_at) VALUES (2, '2026-09-19', 2, 12.00, 27, 95, 8.50, 4122, 926989.60, 16.80, 415230.00, 1288, 14.30, 1091, 222622.82, 18.70, 104620.00, '2026-09-19 15:28:28.695418');
INSERT INTO public.dashboard_metrics (id, metric_date, total_products, total_products_growth, new_products_today, total_inventory, total_inventory_growth, new_inventory_units, today_sales, today_sales_growth, yesterday_sales, today_orders, today_orders_growth, yesterday_orders, today_profit, today_profit_growth, yesterday_profit, recorded_at) VALUES (3, '2026-09-24', 2, 12.00, 27, 95, 8.50, 3955, 794335.60, 16.80, 415230.00, 1262, 14.30, 1091, 190558.82, 18.70, 104620.00, '2026-09-24 11:50:08.367798');


--
-- Data for Name: low_stock_alerts; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.low_stock_alerts (id, product_name, remaining_units, threshold, icon, alert_level) VALUES (1, 'Wireless Earbuds', 8, 20, 'earbuds', 'CRITICAL');
INSERT INTO public.low_stock_alerts (id, product_name, remaining_units, threshold, icon, alert_level) VALUES (2, 'Old Headphone', 12, 20, 'headphones', 'CRITICAL');
INSERT INTO public.low_stock_alerts (id, product_name, remaining_units, threshold, icon, alert_level) VALUES (3, 'Running Shoes', 15, 20, 'shoes', 'WARNING');
INSERT INTO public.low_stock_alerts (id, product_name, remaining_units, threshold, icon, alert_level) VALUES (4, 'Travel Bottle', 18, 20, 'bottle', 'WARNING');
INSERT INTO public.low_stock_alerts (id, product_name, remaining_units, threshold, icon, alert_level) VALUES (5, 'Wireless Earbuds', 8, 20, 'earbuds', 'CRITICAL');
INSERT INTO public.low_stock_alerts (id, product_name, remaining_units, threshold, icon, alert_level) VALUES (6, 'Old Headphone', 12, 20, 'headphones', 'CRITICAL');
INSERT INTO public.low_stock_alerts (id, product_name, remaining_units, threshold, icon, alert_level) VALUES (7, 'Running Shoes', 15, 20, 'shoes', 'WARNING');
INSERT INTO public.low_stock_alerts (id, product_name, remaining_units, threshold, icon, alert_level) VALUES (8, 'Travel Bottle', 18, 20, 'bottle', 'WARNING');
INSERT INTO public.low_stock_alerts (id, product_name, remaining_units, threshold, icon, alert_level) VALUES (9, 'Wireless Earbuds', 8, 20, 'earbuds', 'CRITICAL');
INSERT INTO public.low_stock_alerts (id, product_name, remaining_units, threshold, icon, alert_level) VALUES (10, 'Old Headphone', 12, 20, 'headphones', 'CRITICAL');
INSERT INTO public.low_stock_alerts (id, product_name, remaining_units, threshold, icon, alert_level) VALUES (11, 'Running Shoes', 15, 20, 'shoes', 'WARNING');
INSERT INTO public.low_stock_alerts (id, product_name, remaining_units, threshold, icon, alert_level) VALUES (12, 'Travel Bottle', 18, 20, 'bottle', 'WARNING');


--
-- Data for Name: market_highlights; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (1, 'TRENDING', 'Smart Watch X1', '+24.5%', NULL, true, 'watch');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (2, 'TRENDING', 'Running Shoes', '+18.2%', NULL, true, 'shoes');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (3, 'TRENDING', 'Bluetooth Speaker', '+14.7%', NULL, true, 'speaker');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (4, 'NEWLY_LISTED', 'Gaming Mouse', NULL, 'NEW', true, 'mouse');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (5, 'NEWLY_LISTED', 'Travel Bottle', NULL, 'NEW', true, 'bottle');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (6, 'NEWLY_LISTED', 'Smart Lamp', NULL, 'NEW', true, 'lamp');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (7, 'DECLINING', 'Old Headphone', '-12.4%', NULL, false, 'headphones');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (8, 'DECLINING', 'Classic Bag', '-8.2%', NULL, false, 'bag');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (9, 'DECLINING', 'Formal Shoes', '-5.6%', NULL, false, 'shoes');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (10, 'TRENDING', 'Smart Watch X1', '+24.5%', NULL, true, 'watch');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (11, 'TRENDING', 'Running Shoes', '+18.2%', NULL, true, 'shoes');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (12, 'TRENDING', 'Bluetooth Speaker', '+14.7%', NULL, true, 'speaker');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (13, 'NEWLY_LISTED', 'Gaming Mouse', NULL, 'NEW', true, 'mouse');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (14, 'NEWLY_LISTED', 'Travel Bottle', NULL, 'NEW', true, 'bottle');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (15, 'NEWLY_LISTED', 'Smart Lamp', NULL, 'NEW', true, 'lamp');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (16, 'DECLINING', 'Old Headphone', '-12.4%', NULL, false, 'headphones');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (17, 'DECLINING', 'Classic Bag', '-8.2%', NULL, false, 'bag');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (18, 'DECLINING', 'Formal Shoes', '-5.6%', NULL, false, 'shoes');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (19, 'TRENDING', 'Smart Watch X1', '+24.5%', NULL, true, 'watch');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (20, 'TRENDING', 'Running Shoes', '+18.2%', NULL, true, 'shoes');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (21, 'TRENDING', 'Bluetooth Speaker', '+14.7%', NULL, true, 'speaker');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (22, 'NEWLY_LISTED', 'Gaming Mouse', NULL, 'NEW', true, 'mouse');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (23, 'NEWLY_LISTED', 'Travel Bottle', NULL, 'NEW', true, 'bottle');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (24, 'NEWLY_LISTED', 'Smart Lamp', NULL, 'NEW', true, 'lamp');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (25, 'DECLINING', 'Old Headphone', '-12.4%', NULL, false, 'headphones');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (26, 'DECLINING', 'Classic Bag', '-8.2%', NULL, false, 'bag');
INSERT INTO public.market_highlights (id, section_type, product_name, change_value, badge_label, is_positive, icon) VALUES (27, 'DECLINING', 'Formal Shoes', '-5.6%', NULL, false, 'shoes');


--
-- Data for Name: order_payments; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (4, 'ORD-2312', 'Karthik', '2026-09-19', 100.00, 'Cash', 'Advance payment at order creation', '2026-09-19 23:01:40.287922');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (5, 'ORD-2312', 'Karthik', '2026-09-20', 260.00, 'GPay / UPI', 'Remaining balance cleared tomorrow', '2026-09-19 23:01:57.765936');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (6, 'ORD-2312', 'Karthik', '2026-01-19', 160.00, 'Cash', 'Installment payment', '2026-09-19 23:10:45.676055');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (7, 'ORD-2312', 'Karthik', '2026-09-18', 40.00, 'GPay / UPI', 'Installment payment', '2026-09-19 23:14:27.216428');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (8, 'ORD-4031', 'Ananya Roy', '2026-04-05', 360.00, 'Cash', 'Advance payment at order creation', '2026-09-19 23:36:47.956846');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (9, 'ORD-9989', 'Karthik', '2026-09-19', 360.00, 'Cash', 'Advance payment at order creation', '2026-09-19 23:38:41.971296');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (12, 'ORD-4091', 'Divya', '2026-09-20', 160.00, 'Card', 'Initial payment at order creation', '2026-09-20 00:51:21.06014');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (27, 'ORD-2313', 'ABI GARMENTS', '2026-10-06', 7500.00, 'Cash', 'Initial payment at order creation', '2026-10-06 20:58:31.256986');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (28, 'ORD-9368', 'VIJAY ENTERPRISES', '2026-10-13', 45360.00, 'Bank Transfer', '45,300 NEFT', '2026-10-13 22:21:16.87868');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (29, 'ORD-2313', 'ABI GARMENTS', '2026-10-13', 20000.00, 'PhonePe', '20,000 PHONEPE', '2026-10-13 22:23:36.977824');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (32, 'ORD-2313', 'ABI GARMENTS', '2026-10-25', 10300.00, 'PhonePe', 'Finished', '2026-10-27 12:47:05.978082');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (33, 'ORD-4601', 'BARANI SILKS PRIVATE LIMITED', '2026-10-25', 20000.00, 'Bank Transfer', 'Partial', '2026-10-27 12:51:15.736809');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (34, 'ORD-7139', 'SIMLA TEXTILES', '2026-10-30', 2079.00, 'Bank Transfer', 'Cheque Full Payment', '2026-11-03 22:10:10.660396');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (35, 'ORD-1419', 'Sample', '2026-11-05', 540.00, 'Cash', 'sample , no payment', '2026-11-05 10:27:44.81828');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (36, 'ORD-8501', 'SURYA TEXTILES', '2026-11-07', 20000.00, 'Bank Transfer', 'Installment payment', '2026-11-09 22:29:36.350537');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (37, 'ORD-6693', 'VIJAY ENTERPRISES', '2026-11-26', 13608.00, 'Bank Transfer', '26.11.2026 ( ( Hot look , Sponge ) - 70,000 bill ) 30,000 NEFT Received', '2026-11-30 15:49:05.347735');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (38, 'ORD-9392', 'VIJAY ENTERPRISES', '2026-11-26', 16392.00, 'Bank Transfer', 'Sponge , Hoot look - 70,000 bill ( 30,000 Received NEFT on 26.11.2026 )', '2026-11-30 15:52:17.754696');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (39, 'ORD-8501', 'SURYA TEXTILES', '2026-11-13', 15481.60, 'Bank Transfer', 'bill closed ( 30,000 (11.10.26); 20,000(7.11.26) ; 17,234(13.11.26) )', '2026-11-30 16:12:25.337888');
INSERT INTO public.order_payments (id, order_id, customer_name, payment_date, amount, payment_method, note, created_at) VALUES (40, 'ORD-5757', 'SURYA TEXTILES', '2026-12-06', 26460.00, 'Bank Transfer', 'Bill Closed', '2026-12-06 23:46:21.222514');


--
-- Data for Name: orders; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.orders (id, customer_name, items_summary, total_amount, delivery_address, fulfillment_status, order_timestamp, created_at, paid_amount, balance_amount, payment_status, product_id, order_date, billing_type, payment_method, payment_note) VALUES ('ORD-5757', 'SURYA TEXTILES', 'Sponge Bra (30: 6, 32: 6, 34: 6, 36: 6, 38: 5, 40: 6 - Total: 35 pcs) [Rate: ₹720.00 + 5.0% GST]', 26460.00, 'CHARAVA', 'Delivered', 'Today, 10:23 AM', '2026-11-05 10:23:55.740836', 26460.00, 0.00, 'Paid', 'p_1793724411893', '2026-11-05', 'With Bill - 142', 'Bank Transfer', '');
INSERT INTO public.orders (id, customer_name, items_summary, total_amount, delivery_address, fulfillment_status, order_timestamp, created_at, paid_amount, balance_amount, payment_status, product_id, order_date, billing_type, payment_method, payment_note) VALUES ('ORD-9368', 'VIJAY ENTERPRISES', 'HOT-LOOK BRA (32: 24, 34: 36, 36: 36, 38: 12, 40: 12 - Total: 120 pcs) [Rate: ₹360.00 + 5.0% GST]', 45360.00, 'KOLLAM', 'Delivered', 'Today, 09:54 AM', '2026-10-06 09:54:44.334499', 45360.00, 0.00, 'Paid', 'p_1790237962747', '2026-10-06', 'With Bill - 136 ( HOT-LOOK )', 'Bank Transfer', '');
INSERT INTO public.orders (id, customer_name, items_summary, total_amount, delivery_address, fulfillment_status, order_timestamp, created_at, paid_amount, balance_amount, payment_status, product_id, order_date, billing_type, payment_method, payment_note) VALUES ('ORD-2313', 'ABI GARMENTS', 'HOT-LOOK BRA (32: 24, 34: 26, 36: 26, 38: 12, 40: 12 - Total: 100 pcs) [Rate: ₹360.00 + 5.0% GST]', 37800.00, 'DLPM', 'Delivered', 'Today, 08:58 PM', '2026-10-06 20:58:31.256986', 37800.00, 0.00, 'Paid', 'p_1790237962747', '2026-10-06', 'With Bill - 137 ( HOT-LOOK )', 'Cash', '');
INSERT INTO public.orders (id, customer_name, items_summary, total_amount, delivery_address, fulfillment_status, order_timestamp, created_at, paid_amount, balance_amount, payment_status, product_id, order_date, billing_type, payment_method, payment_note) VALUES ('ORD-4601', 'BARANI SILKS PRIVATE LIMITED', 'HOT-LOOK BRA (32: 44, 34: 26, 36: 26, 38: 12, 40: 12 - Total: 120 pcs) [Rate: ₹372.00 + 5.0% GST]', 46872.00, 'TENKASI', 'Delivered', 'Today, 09:48 AM', '2026-10-06 09:48:46.89267', 20000.00, 26872.00, 'Partial', 'p_1790237962747', '2026-10-06', 'With Bill - 135 ( HOT-LOOK )', 'Bank Transfer', '');
INSERT INTO public.orders (id, customer_name, items_summary, total_amount, delivery_address, fulfillment_status, order_timestamp, created_at, paid_amount, balance_amount, payment_status, product_id, order_date, billing_type, payment_method, payment_note) VALUES ('ORD-7421', 'GURU TEX', 'HOT-LOOK BRA (32: 25, 34: 20, 36: 15, 38: 5, 40: 5 - Total: 70 pcs) [Rate: ₹402.00 + 5.0% GST]', 29547.00, 'Tiruvarur , Tamilnadu', 'Delivered', 'Today, 10:22 PM', '2026-11-03 22:22:27.40717', 0.00, 29547.00, 'Unpaid', 'p_1790237962747', '2026-11-03', 'With Bill - Last Page Of Bill', '-', '');
INSERT INTO public.orders (id, customer_name, items_summary, total_amount, delivery_address, fulfillment_status, order_timestamp, created_at, paid_amount, balance_amount, payment_status, product_id, order_date, billing_type, payment_method, payment_note) VALUES ('ORD-1419', 'Sample', 'Sponge Bra (38: 1 - Total: 1 pcs)', 540.00, 'Shop', 'Delivered', 'Today, 10:26 AM', '2026-11-05 10:26:42.409186', 540.00, 0.00, 'Paid', 'p_1793724411893', '2026-11-05', 'Without Bill - Sample for order', 'Cash', '');
INSERT INTO public.orders (id, customer_name, items_summary, total_amount, delivery_address, fulfillment_status, order_timestamp, created_at, paid_amount, balance_amount, payment_status, product_id, order_date, billing_type, payment_method, payment_note) VALUES ('ORD-6693', 'VIJAY ENTERPRISES', 'HOT-LOOK BRA (32: 12, 34: 12, 36: 12 - Total: 36 pcs) [Rate: ₹360.00 + 5.0% GST]', 13608.00, 'KOLLAM', 'Delivered', 'Today, 10:27 PM', '2026-11-03 22:27:41.680339', 13608.00, 0.00, 'Paid', 'p_1790237962747', '2026-11-03', 'With Bill - 141 with sponge', 'Bank Transfer', '');
INSERT INTO public.orders (id, customer_name, items_summary, total_amount, delivery_address, fulfillment_status, order_timestamp, created_at, paid_amount, balance_amount, payment_status, product_id, order_date, billing_type, payment_method, payment_note) VALUES ('ORD-8501', 'SURYA TEXTILES', 'HOT-LOOK BRA (32: 24, 34: 24, 36: 24, 38: 8, 40: 8 - Total: 88 pcs) [Rate: ₹384.00 + 5.0% GST]', 35481.60, 'CHARAVA', 'Delivered', 'Today, 10:55 PM', '2026-09-24 22:55:35.713096', 35481.60, 0.00, 'Paid', 'p_1790237962747', '2026-09-24', 'With Bill - 134 ( 67,234 ) Mould , Hot-Look', 'Bank Transfer', '');
INSERT INTO public.orders (id, customer_name, items_summary, total_amount, delivery_address, fulfillment_status, order_timestamp, created_at, paid_amount, balance_amount, payment_status, product_id, order_date, billing_type, payment_method, payment_note) VALUES ('ORD-2265', 'PM TEX', 'HOT-LOOK BRA (32: 1, 34: 1, 36: 1 - Total: 3 pcs) [Rate: ₹390.00/pc]', 1170.00, 'MADURAI', 'Delivered', 'Today, 04:17 PM', '2026-10-16 16:17:16.221219', 0.00, 1170.00, 'Unpaid', 'p_1790237962747', '2026-10-16', 'Without Bill - SAMPLE', '-', '');
INSERT INTO public.orders (id, customer_name, items_summary, total_amount, delivery_address, fulfillment_status, order_timestamp, created_at, paid_amount, balance_amount, payment_status, product_id, order_date, billing_type, payment_method, payment_note) VALUES ('ORD-9392', 'VIJAY ENTERPRISES', 'Sponge Bra (30: 6, 32: 18, 34: 18, 36: 18, 38: 18, 40: 6 - Total: 84 pcs) [Rate: ₹636.00 + 5.0% GST]', 56095.20, 'KOLLAM', 'Delivered', 'Today, 10:34 PM', '2026-11-03 22:34:38.378132', 16392.00, 39703.20, 'Partial', 'p_1793724411893', '2026-11-03', 'With Bill - 141 with hot look', 'Bank Transfer', '');
INSERT INTO public.orders (id, customer_name, items_summary, total_amount, delivery_address, fulfillment_status, order_timestamp, created_at, paid_amount, balance_amount, payment_status, product_id, order_date, billing_type, payment_method, payment_note) VALUES ('ORD-7139', 'SIMLA TEXTILES', 'HOT-LOOK BRA (32: 1, 34: 1, 36: 1, 38: 1, 40: 1 - Total: 5 pcs) [Rate: ₹396.00 + 5.0% GST]', 2079.00, 'KOTTIYAM , KERALA', 'Delivered', 'Today, 04:25 PM', '2026-10-16 16:25:27.120758', 2079.00, 0.00, 'Paid', 'p_1790237962747', '2026-10-16', 'With Bill - 138', 'Bank Transfer', '');
INSERT INTO public.orders (id, customer_name, items_summary, total_amount, delivery_address, fulfillment_status, order_timestamp, created_at, paid_amount, balance_amount, payment_status, product_id, order_date, billing_type, payment_method, payment_note) VALUES ('ORD-9837', 'SUBRAMANIYAN ( ABI GARMENTS )', 'HOT-LOOK BRA (32: 15, 34: 10, 36: 10 - Total: 35 pcs) [Rate: ₹360.00 + 5.0% GST]', 13230.00, 'Malappuram , Kerala', 'Delivered', 'Today, 09:28 PM', '2026-10-16 21:28:11.797938', 0.00, 13230.00, 'Unpaid', 'p_1790237962747', '2026-10-16', 'With Bill - 139 , SAMPLE', '-', '');


--
-- Data for Name: product_sales_history; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (85, 'p_1790237962747', '2026-10-16', '32', 15, 360.00, 5400.00, 236, 201, '2026-10-16 21:28:11.81', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (86, 'p_1790237962747', '2026-10-16', '34', 10, 360.00, 3600.00, 236, 201, '2026-10-16 21:28:11.836', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (87, 'p_1790237962747', '2026-10-16', '36', 10, 360.00, 3600.00, 236, 201, '2026-10-16 21:28:11.837', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (77, 'p_1790237962747', '2026-10-16', '32', 1, 390.00, 390.00, 209, 206, '2026-10-16 16:17:16.245', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (78, 'p_1790237962747', '2026-10-16', '34', 1, 390.00, 390.00, 209, 206, '2026-10-16 16:17:16.263', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (79, 'p_1790237962747', '2026-10-16', '36', 1, 390.00, 390.00, 209, 206, '2026-10-16 16:17:16.265', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (80, 'p_1790237962747', '2026-10-16', '32', 1, 396.00, 396.00, 206, 201, '2026-10-16 16:25:27.132', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (81, 'p_1790237962747', '2026-10-16', '34', 1, 396.00, 396.00, 206, 201, '2026-10-16 16:25:27.135', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (82, 'p_1790237962747', '2026-10-16', '36', 1, 396.00, 396.00, 206, 201, '2026-10-16 16:25:27.135', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (83, 'p_1790237962747', '2026-10-16', '38', 1, 396.00, 396.00, 206, 201, '2026-10-16 16:25:27.137', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (84, 'p_1790237962747', '2026-10-16', '40', 1, 396.00, 396.00, 206, 201, '2026-10-16 16:25:27.137', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (69, 'p_1790237962747', '2026-10-06', '32', 24, 360.00, 8640.00, 344, 244, '2026-10-06 20:58:31.273', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (70, 'p_1790237962747', '2026-10-06', '34', 26, 360.00, 9360.00, 344, 244, '2026-10-06 20:58:31.307', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (71, 'p_1790237962747', '2026-10-06', '36', 26, 360.00, 9360.00, 344, 244, '2026-10-06 20:58:31.308', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (72, 'p_1790237962747', '2026-10-06', '38', 12, 360.00, 4320.00, 344, 244, '2026-10-06 20:58:31.309', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (73, 'p_1790237962747', '2026-10-06', '40', 12, 360.00, 4320.00, 344, 244, '2026-10-06 20:58:31.311', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (54, 'p_1790237962747', '2026-09-24', '32', 24, 384.00, 9216.00, 672, 584, '2026-09-24 22:55:35.736', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (55, 'p_1790237962747', '2026-09-24', '34', 24, 384.00, 9216.00, 672, 584, '2026-09-24 22:55:37.479', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (56, 'p_1790237962747', '2026-09-24', '36', 24, 384.00, 9216.00, 672, 584, '2026-09-24 22:55:37.482', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (57, 'p_1790237962747', '2026-09-24', '38', 8, 384.00, 3072.00, 672, 584, '2026-09-24 22:55:37.485', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (58, 'p_1790237962747', '2026-09-24', '40', 8, 384.00, 3072.00, 672, 584, '2026-09-24 22:55:37.486', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (59, 'p_1790237962747', '2026-10-06', '32', 44, 372.00, 16368.00, 584, 464, '2026-10-06 09:48:46.92', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (60, 'p_1790237962747', '2026-10-06', '34', 26, 372.00, 9672.00, 584, 464, '2026-10-06 09:48:48.591', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (61, 'p_1790237962747', '2026-10-06', '36', 26, 372.00, 9672.00, 584, 464, '2026-10-06 09:48:48.593', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (62, 'p_1790237962747', '2026-10-06', '38', 12, 372.00, 4464.00, 584, 464, '2026-10-06 09:48:48.594', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (63, 'p_1790237962747', '2026-10-06', '40', 12, 372.00, 4464.00, 584, 464, '2026-10-06 09:48:48.596', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (102, 'p_1793724411893', '2026-11-05', '30', 6, 720.00, 4320.00, 36, 1, '2026-11-05 10:23:55.758', 'ORD-5757');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (103, 'p_1793724411893', '2026-11-05', '32', 6, 720.00, 4320.00, 36, 1, '2026-11-05 10:23:55.764', 'ORD-5757');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (104, 'p_1793724411893', '2026-11-05', '34', 6, 720.00, 4320.00, 36, 1, '2026-11-05 10:23:55.765', 'ORD-5757');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (105, 'p_1793724411893', '2026-11-05', '36', 6, 720.00, 4320.00, 36, 1, '2026-11-05 10:23:55.766', 'ORD-5757');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (106, 'p_1793724411893', '2026-11-05', '38', 5, 720.00, 3600.00, 36, 1, '2026-11-05 10:23:55.767', 'ORD-5757');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (107, 'p_1793724411893', '2026-11-05', '40', 6, 720.00, 4320.00, 36, 1, '2026-11-05 10:23:55.771', 'ORD-5757');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (108, 'p_1793724411893', '2026-11-05', '38', 1, 540.00, 540.00, 1, 0, '2026-11-05 10:26:42.419', 'ORD-1419');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (64, 'p_1790237962747', '2026-10-06', '32', 24, 360.00, 8640.00, 464, 344, '2026-10-06 09:54:44.35', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (65, 'p_1790237962747', '2026-10-06', '34', 36, 360.00, 12960.00, 464, 344, '2026-10-06 09:54:44.364', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (66, 'p_1790237962747', '2026-10-06', '36', 36, 360.00, 12960.00, 464, 344, '2026-10-06 09:54:44.365', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (67, 'p_1790237962747', '2026-10-06', '38', 12, 360.00, 4320.00, 464, 344, '2026-10-06 09:54:44.365', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (68, 'p_1790237962747', '2026-10-06', '40', 12, 360.00, 4320.00, 464, 344, '2026-10-06 09:54:44.366', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (74, 'p_1790237962747', '2026-10-15', '32', 15, 378.00, 5670.00, 244, 209, '2026-10-15 12:17:08.162', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (75, 'p_1790237962747', '2026-10-15', '34', 10, 378.00, 3780.00, 244, 209, '2026-10-15 12:17:08.188', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (76, 'p_1790237962747', '2026-10-15', '36', 10, 378.00, 3780.00, 244, 209, '2026-10-15 12:17:08.19', NULL);
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (88, 'p_1790237962747', '2026-11-03', '32', 25, 402.00, 10050.00, 201, 131, '2026-11-03 22:22:27.422', 'ORD-7421');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (89, 'p_1790237962747', '2026-11-03', '34', 20, 402.00, 8040.00, 201, 131, '2026-11-03 22:22:27.439', 'ORD-7421');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (90, 'p_1790237962747', '2026-11-03', '36', 15, 402.00, 6030.00, 201, 131, '2026-11-03 22:22:27.44', 'ORD-7421');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (91, 'p_1790237962747', '2026-11-03', '38', 5, 402.00, 2010.00, 201, 131, '2026-11-03 22:22:27.44', 'ORD-7421');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (92, 'p_1790237962747', '2026-11-03', '40', 5, 402.00, 2010.00, 201, 131, '2026-11-03 22:22:27.44', 'ORD-7421');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (93, 'p_1790237962747', '2026-11-03', '32', 12, 360.00, 4320.00, 131, 95, '2026-11-03 22:27:41.704', 'ORD-6693');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (94, 'p_1790237962747', '2026-11-03', '34', 12, 360.00, 4320.00, 131, 95, '2026-11-03 22:27:41.708', 'ORD-6693');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (95, 'p_1790237962747', '2026-11-03', '36', 12, 360.00, 4320.00, 131, 95, '2026-11-03 22:27:41.708', 'ORD-6693');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (96, 'p_1793724411893', '2026-11-03', '30', 6, 636.00, 3816.00, 120, 36, '2026-11-03 22:34:38.393', 'ORD-9392');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (97, 'p_1793724411893', '2026-11-03', '32', 18, 636.00, 11448.00, 120, 36, '2026-11-03 22:34:38.395', 'ORD-9392');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (98, 'p_1793724411893', '2026-11-03', '34', 18, 636.00, 11448.00, 120, 36, '2026-11-03 22:34:38.396', 'ORD-9392');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (99, 'p_1793724411893', '2026-11-03', '36', 18, 636.00, 11448.00, 120, 36, '2026-11-03 22:34:38.396', 'ORD-9392');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (100, 'p_1793724411893', '2026-11-03', '38', 18, 636.00, 11448.00, 120, 36, '2026-11-03 22:34:38.4', 'ORD-9392');
INSERT INTO public.product_sales_history (id, product_id, sale_date, size_name, quantity, unit_price, total_amount, stock_before, stock_after, created_at, order_id) VALUES (101, 'p_1793724411893', '2026-11-03', '40', 6, 636.00, 3816.00, 120, 36, '2026-11-03 22:34:38.4', 'ORD-9392');


--
-- Data for Name: product_sizes; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.product_sizes (id, product_id, size_name, stock, sold, created_at) VALUES (89, 'p_1790237962747', '32', 34, 170, '2026-09-24 13:50:56.554769');
INSERT INTO public.product_sizes (id, product_id, size_name, stock, sold, created_at) VALUES (90, 'p_1790237962747', '34', 24, 156, '2026-09-24 13:51:11.694233');
INSERT INTO public.product_sizes (id, product_id, size_name, stock, sold, created_at) VALUES (91, 'p_1790237962747', '36', 17, 151, '2026-09-24 13:51:32.17069');
INSERT INTO public.product_sizes (id, product_id, size_name, stock, sold, created_at) VALUES (97, 'p_1793724411893', '30', 0, 12, '2026-11-03 22:16:52.098134');
INSERT INTO public.product_sizes (id, product_id, size_name, stock, sold, created_at) VALUES (98, 'p_1793724411893', '32', 0, 24, '2026-11-03 22:16:52.115795');
INSERT INTO public.product_sizes (id, product_id, size_name, stock, sold, created_at) VALUES (99, 'p_1793724411893', '34', 0, 24, '2026-11-03 22:16:52.116461');
INSERT INTO public.product_sizes (id, product_id, size_name, stock, sold, created_at) VALUES (100, 'p_1793724411893', '36', 0, 24, '2026-11-03 22:16:52.116998');
INSERT INTO public.product_sizes (id, product_id, size_name, stock, sold, created_at) VALUES (102, 'p_1793724411893', '40', 0, 12, '2026-11-03 22:16:52.117949');
INSERT INTO public.product_sizes (id, product_id, size_name, stock, sold, created_at) VALUES (101, 'p_1793724411893', '38', 0, 24, '2026-11-03 22:16:52.117454');
INSERT INTO public.product_sizes (id, product_id, size_name, stock, sold, created_at) VALUES (92, 'p_1790237962747', '38', 10, 50, '2026-09-24 13:51:45.651478');
INSERT INTO public.product_sizes (id, product_id, size_name, stock, sold, created_at) VALUES (93, 'p_1790237962747', '40', 10, 50, '2026-09-24 13:52:00.865844');


--
-- Data for Name: product_stock_additions; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.product_stock_additions (id, product_id, product_name, addition_date, quantity, size_breakdown, stock_before, stock_after, cost_price, supplier, note, created_at) VALUES (8, 'p_1790237962747', 'HOT-LOOK BRA', '2026-09-23', 672, 'All Sizes (Initial Catalog)', 0, 672, 0.00, 'Initial Stock Setup', 'Opening Inventory', '2026-09-23 21:31:32.691629');
INSERT INTO public.product_stock_additions (id, product_id, product_name, addition_date, quantity, size_breakdown, stock_before, stock_after, cost_price, supplier, note, created_at) VALUES (10, 'p_1790237962747', 'HOT-LOOK BRA', '2026-10-16', 35, 'HOT-LOOK BRA (32: 15, 34: 10, 36: 10 - Total: 35 pcs) [Rate: ₹378.00/pc]', 0, 0, 0.00, 'Order Restock', 'Restocked on payment removal for order ORD-3190', '2026-10-16 21:14:49.088848');
INSERT INTO public.product_stock_additions (id, product_id, product_name, addition_date, quantity, size_breakdown, stock_before, stock_after, cost_price, supplier, note, created_at) VALUES (11, 'p_1793724411893', 'Sponge Bra', '2026-11-04', 120, 'All Sizes (Initial Catalog)', 0, 120, 0.00, 'Initial Stock Setup', 'Opening Inventory', '2026-11-04 10:18:44.006601');


--
-- Data for Name: products; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.products (id, name, category, price, stock, today_sold, revenue, status, trend_rate, change_7d, change_30d, is_newly_listed, is_trending, is_declining, icon, created_at, updated_at, initial_stock, profit_margin, cost_price, est_profit_amount) VALUES ('p_1790237962747', 'HOT-LOOK BRA', 'BRA', 300.00, 95, 0, 227712.00, 'Growing', 10.00, 5.00, 12.00, true, false, false, 'box', '2026-09-24 13:49:22.781549', '2026-11-03 22:27:41.680339', 672, 20.00, 240.00, 60.00);
INSERT INTO public.products (id, name, category, price, stock, today_sold, revenue, status, trend_rate, change_7d, change_30d, is_newly_listed, is_trending, is_declining, icon, created_at, updated_at, initial_stock, profit_margin, cost_price, est_profit_amount) VALUES ('p_1793724411893', 'Sponge Bra', 'BRA', 540.00, 0, 0, 79164.00, 'Growing', 10.00, 5.00, 12.00, true, false, false, 'box', '2026-11-03 22:16:52.070578', '2026-11-05 10:26:42.409186', 120, 25.00, 0.00, 135.00);


--
-- Data for Name: sales_performance; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (1, 'Today', 'Mon', 4.20, 210, 1);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (2, 'Today', 'Tue', 5.80, 290, 2);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (3, 'Today', 'Wed', 4.80, 240, 3);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (4, 'Today', 'Thu', 6.20, 310, 4);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (5, 'Today', 'Fri', 6.90, 345, 5);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (6, 'Today', 'Sat', 7.80, 390, 6);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (7, 'Today', 'Sun', 9.60, 480, 7);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (8, 'Today', 'Mon', 4.20, 210, 1);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (9, 'Today', 'Tue', 5.80, 290, 2);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (10, 'Today', 'Wed', 4.80, 240, 3);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (11, 'Today', 'Thu', 6.20, 310, 4);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (12, 'Today', 'Fri', 6.90, 345, 5);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (13, 'Today', 'Sat', 7.80, 390, 6);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (14, 'Today', 'Sun', 9.60, 480, 7);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (15, 'Today', 'Mon', 4.20, 210, 1);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (16, 'Today', 'Tue', 5.80, 290, 2);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (17, 'Today', 'Wed', 4.80, 240, 3);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (18, 'Today', 'Thu', 6.20, 310, 4);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (19, 'Today', 'Fri', 6.90, 345, 5);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (20, 'Today', 'Sat', 7.80, 390, 6);
INSERT INTO public.sales_performance (id, period_type, point_label, sales_volume, orders_volume, sort_order) VALUES (21, 'Today', 'Sun', 9.60, 480, 7);


--
-- Data for Name: system_settings; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.system_settings (id, setting_key, setting_value, description) VALUES (1, 'BASE_CURRENCY', 'INR', 'Base operational currency');
INSERT INTO public.system_settings (id, setting_key, setting_value, description) VALUES (2, 'CURRENCY_SYMBOL', '₹', 'Currency display symbol');
INSERT INTO public.system_settings (id, setting_key, setting_value, description) VALUES (3, 'LOW_STOCK_THRESHOLD', '20', 'Threshold to trigger low stock warnings');
INSERT INTO public.system_settings (id, setting_key, setting_value, description) VALUES (4, 'AUTO_SUPPLIER_REORDER', 'true', 'Automatically create PO when units < 15');
INSERT INTO public.system_settings (id, setting_key, setting_value, description) VALUES (5, 'ADMIN_NAME', 'Admin', 'Platform administrator display name');
INSERT INTO public.system_settings (id, setting_key, setting_value, description) VALUES (6, 'ADMIN_ROLE', 'Super Admin', 'Admin role clearance');


--
-- Data for Name: transactions; Type: TABLE DATA; Schema: public; Owner: postgres
--

INSERT INTO public.transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text, created_at) VALUES ('txn_1791300511328', 'ABI GARMENTS', 'HOT-LOOK BRA (32: 24, 34: 26, 36: 26, 38: 12, 40: 12 - Total: 100 pcs) [Rate: ₹360.00 + 5.0% GST]', 7500.00, 'Cash', 'Partial', 'Just Now', '2026-10-06 20:58:31.256986');
INSERT INTO public.transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text, created_at) VALUES ('txn_1791910276899', 'VIJAY ENTERPRISES', 'Installment Payment for Order ORD-9368', 45360.00, 'Bank Transfer', 'Completed', 'Just Now', '2026-10-13 22:21:16.87868');
INSERT INTO public.transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text, created_at) VALUES ('txn_1791910416987', 'ABI GARMENTS', 'Installment Payment for Order ORD-2313', 20000.00, 'PhonePe', 'Partial', 'Just Now', '2026-10-13 22:23:36.977824');
INSERT INTO public.transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text, created_at) VALUES ('txn_1793085426007', 'ABI GARMENTS', 'Installment Payment for Order ORD-2313', 10300.00, 'PhonePe', 'Completed', 'Just Now', '2026-10-27 12:47:05.978082');
INSERT INTO public.transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text, created_at) VALUES ('txn_1793085675759', 'BARANI SILKS PRIVATE LIMITED', 'Installment Payment for Order ORD-4601', 20000.00, 'Bank Transfer', 'Partial', 'Just Now', '2026-10-27 12:51:15.736809');
INSERT INTO public.transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text, created_at) VALUES ('txn_1793724010674', 'SIMLA TEXTILES', 'Installment Payment for Order ORD-7139', 2079.00, 'Bank Transfer', 'Completed', 'Just Now', '2026-11-03 22:10:10.660396');
INSERT INTO public.transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text, created_at) VALUES ('txn_1793854664834', 'Sample', 'Installment Payment for Order ORD-1419', 540.00, 'Cash', 'Completed', 'Just Now', '2026-11-05 10:27:44.81828');
INSERT INTO public.transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text, created_at) VALUES ('txn_1794243576377', 'SURYA TEXTILES', 'Installment Payment for Order ORD-8501', 20000.00, 'Bank Transfer', 'Partial', 'Just Now', '2026-11-09 22:29:36.350537');
INSERT INTO public.transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text, created_at) VALUES ('txn_1796033945384', 'VIJAY ENTERPRISES', 'Installment Payment for Order ORD-6693', 13608.00, 'Bank Transfer', 'Completed', 'Just Now', '2026-11-30 15:49:05.347735');
INSERT INTO public.transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text, created_at) VALUES ('txn_1796034137770', 'VIJAY ENTERPRISES', 'Installment Payment for Order ORD-9392', 16392.00, 'Bank Transfer', 'Partial', 'Just Now', '2026-11-30 15:52:17.754696');
INSERT INTO public.transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text, created_at) VALUES ('txn_1796035345380', 'SURYA TEXTILES', 'Installment Payment for Order ORD-8501', 15481.60, 'Bank Transfer', 'Completed', 'Just Now', '2026-11-30 16:12:25.337888');
INSERT INTO public.transactions (id, customer_name, purchased_items, amount, payment_method, payment_status, timestamp_text, created_at) VALUES ('txn_1796580981247', 'SURYA TEXTILES', 'Installment Payment for Order ORD-5757', 26460.00, 'Bank Transfer', 'Completed', 'Just Now', '2026-12-06 23:46:21.222514');


--
-- Name: categories_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.categories_id_seq', 22, true);


--
-- Name: dashboard_metrics_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.dashboard_metrics_id_seq', 3, true);


--
-- Name: low_stock_alerts_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.low_stock_alerts_id_seq', 12, true);


--
-- Name: market_highlights_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.market_highlights_id_seq', 27, true);


--
-- Name: order_payments_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.order_payments_id_seq', 40, true);


--
-- Name: product_sales_history_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.product_sales_history_id_seq', 108, true);


--
-- Name: product_sizes_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.product_sizes_id_seq', 102, true);


--
-- Name: product_stock_additions_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.product_stock_additions_id_seq', 11, true);


--
-- Name: sales_performance_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.sales_performance_id_seq', 21, true);


--
-- Name: system_settings_id_seq; Type: SEQUENCE SET; Schema: public; Owner: postgres
--

SELECT pg_catalog.setval('public.system_settings_id_seq', 8, true);


--
-- Name: categories categories_name_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.categories
    ADD CONSTRAINT categories_name_key UNIQUE (name);


--
-- Name: categories categories_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.categories
    ADD CONSTRAINT categories_pkey PRIMARY KEY (id);


--
-- Name: dashboard_metrics dashboard_metrics_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.dashboard_metrics
    ADD CONSTRAINT dashboard_metrics_pkey PRIMARY KEY (id);


--
-- Name: low_stock_alerts low_stock_alerts_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.low_stock_alerts
    ADD CONSTRAINT low_stock_alerts_pkey PRIMARY KEY (id);


--
-- Name: market_highlights market_highlights_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.market_highlights
    ADD CONSTRAINT market_highlights_pkey PRIMARY KEY (id);


--
-- Name: order_payments order_payments_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.order_payments
    ADD CONSTRAINT order_payments_pkey PRIMARY KEY (id);


--
-- Name: orders orders_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.orders
    ADD CONSTRAINT orders_pkey PRIMARY KEY (id);


--
-- Name: product_sales_history product_sales_history_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.product_sales_history
    ADD CONSTRAINT product_sales_history_pkey PRIMARY KEY (id);


--
-- Name: product_sizes product_sizes_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.product_sizes
    ADD CONSTRAINT product_sizes_pkey PRIMARY KEY (id);


--
-- Name: product_sizes product_sizes_product_id_size_name_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.product_sizes
    ADD CONSTRAINT product_sizes_product_id_size_name_key UNIQUE (product_id, size_name);


--
-- Name: product_stock_additions product_stock_additions_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.product_stock_additions
    ADD CONSTRAINT product_stock_additions_pkey PRIMARY KEY (id);


--
-- Name: products products_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.products
    ADD CONSTRAINT products_pkey PRIMARY KEY (id);


--
-- Name: sales_performance sales_performance_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.sales_performance
    ADD CONSTRAINT sales_performance_pkey PRIMARY KEY (id);


--
-- Name: system_settings system_settings_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.system_settings
    ADD CONSTRAINT system_settings_pkey PRIMARY KEY (id);


--
-- Name: system_settings system_settings_setting_key_key; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.system_settings
    ADD CONSTRAINT system_settings_setting_key_key UNIQUE (setting_key);


--
-- Name: transactions transactions_pkey; Type: CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.transactions
    ADD CONSTRAINT transactions_pkey PRIMARY KEY (id);


--
-- Name: idx_order_payments_date; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_order_payments_date ON public.order_payments USING btree (payment_date);


--
-- Name: idx_order_payments_oid; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_order_payments_oid ON public.order_payments USING btree (order_id);


--
-- Name: idx_product_sizes_pid; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_product_sizes_pid ON public.product_sizes USING btree (product_id);


--
-- Name: idx_products_category; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_products_category ON public.products USING btree (category);


--
-- Name: idx_products_status; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_products_status ON public.products USING btree (status);


--
-- Name: idx_psa_date; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_psa_date ON public.product_stock_additions USING btree (addition_date);


--
-- Name: idx_psa_prod_date; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_psa_prod_date ON public.product_stock_additions USING btree (product_id, addition_date);


--
-- Name: idx_psh_order_id; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_psh_order_id ON public.product_sales_history USING btree (order_id);


--
-- Name: idx_psh_prod_date; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_psh_prod_date ON public.product_sales_history USING btree (product_id, sale_date);


--
-- Name: idx_sales_period; Type: INDEX; Schema: public; Owner: postgres
--

CREATE INDEX idx_sales_period ON public.sales_performance USING btree (period_type);


--
-- Name: product_sales_history product_sales_history_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.product_sales_history
    ADD CONSTRAINT product_sales_history_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: product_sizes product_sizes_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.product_sizes
    ADD CONSTRAINT product_sizes_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- Name: product_stock_additions product_stock_additions_product_id_fkey; Type: FK CONSTRAINT; Schema: public; Owner: postgres
--

ALTER TABLE ONLY public.product_stock_additions
    ADD CONSTRAINT product_stock_additions_product_id_fkey FOREIGN KEY (product_id) REFERENCES public.products(id) ON DELETE CASCADE;


--
-- PostgreSQL database dump complete
--

\unrestrict KbZA4ojiQ7MS8MNoqVMD4KnhOTrrVGWVNHMS8zuwL1TEu57BM8wTtpe8nOIbgWc

