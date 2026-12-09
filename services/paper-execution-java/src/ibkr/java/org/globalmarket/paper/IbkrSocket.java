package org.globalmarket.paper;

import com.ib.client.*;
import java.time.Duration;

/** Explicit loopback Paper connection. Never started by the application's default CLI. */
public final class IbkrSocket implements IbkrBroker.Wire, IbkrFacts.Wire, AutoCloseable {
  private final IbkrCallbacks callbacks;
  private final EJavaSignal signal = new EJavaSignal();
  private final EClientSocket client;
  private final String account;
  private final int clientId;
  private volatile boolean stopped;

  public IbkrSocket(IbkrCallbacks callbacks, String account, int clientId) {
    Order.require(account.matches("DU[A-Za-z0-9_]+") && clientId > 0, "paper_identity_required");
    this.callbacks = callbacks;
    this.account = account;
    this.clientId = clientId;
    client = new EClientSocket(callbacks, signal);
  }

  public void connect(String host, int port, boolean explicitlyAuthorized) {
    Order.require(
        explicitlyAuthorized && host.equals("127.0.0.1") && (port == 4002 || port == 7497),
        "explicit_loopback_paper_connection_required");
    client.eConnect(host, port, clientId);
    if (!client.isConnected()) throw new IllegalStateException("paper_connection_failed");
    var reader = new EReader(client, signal);
    reader.start();
    var thread =
        new Thread(
            () -> {
              while (!stopped && client.isConnected()) {
                signal.waitForSignal();
                try {
                  reader.processMsgs();
                } catch (Exception e) {
                  callbacks.error(e);
                  close();
                }
              }
            },
            "ibkr-paper-callbacks");
    thread.setDaemon(true);
    thread.start();
    long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
    while (System.nanoTime() < deadline
        && (callbacks.nextId.get() < 0 || callbacks.accounts.isEmpty())) {
      try {
        Thread.sleep(10);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        close();
        throw new IllegalStateException(e);
      }
    }
    try {
      assertConnected();
    } catch (RuntimeException e) {
      close();
      throw e;
    }
  }

  IbkrCallbacks callbacks() {
    return callbacks;
  }

  public void assertConnected() {
    if (stopped
        || !client.isConnected()
        || !callbacks.accounts.contains(account)
        || callbacks.accounts.stream().anyMatch(a -> !a.startsWith("DU"))
        || callbacks.nextId.get() < 0)
      throw new IllegalStateException("verified_paper_connection_required");
  }

  @Override
  public int clientId() {
    return clientId;
  }

  @Override
  public int nextOrderId() {
    assertConnected();
    return callbacks.nextId.getAndIncrement();
  }

  @Override
  public void place(Order.Intent intent, Order.Binding binding) {
    assertConnected();
    Order.require(
        intent.account().equals(account) && binding.clientId() == clientId,
        "paper_account_mismatch");
    var contract = new Contract();
    contract.conid(intent.conId());
    contract.secType("STK");
    contract.currency(intent.currency());
    contract.exchange(intent.market().equals("JP") ? "TSEJ" : "SMART");
    var order = new com.ib.client.Order();
    order.account(account);
    order.orderRef(binding.orderRef());
    order.action(intent.side());
    order.orderType("LMT");
    order.totalQuantity(Decimal.get(intent.quantity()));
    order.lmtPrice(intent.limitPrice().doubleValue());
    order.tif("DAY");
    order.outsideRth(false);
    order.transmit(true);
    client.placeOrder(binding.orderId(), contract, order);
  }

  @Override
  public void cancel(Order.Binding binding) {
    assertConnected();
    Order.require(binding.clientId() == clientId, "client_id_mismatch");
    client.cancelOrder(binding.orderId(), new OrderCancel());
  }

  @Override
  public void query(int requestId, String selectedAccount) {
    assertConnected();
    Order.require(selectedAccount.equals(account), "account_mismatch");
    client.reqAllOpenOrders();
    client.reqCompletedOrders(false);
    var filter = new ExecutionFilter();
    filter.acctCode(account);
    client.reqExecutions(requestId, filter);
    client.reqPositionsMulti(requestId, account, "");
  }

  @Override
  public void endQuery(int id) {
    if (client.isConnected()) client.cancelPositionsMulti(id);
  }

  @Override
  public void qualify(int id, String symbol) {
    assertConnected();
    Order.require(symbol.matches("[A-Z0-9]{1,12}\\.(US|T)"), "unsupported_symbol");
    var c = new Contract();
    c.symbol(symbol.substring(0, symbol.lastIndexOf('.')));
    c.secType("STK");
    c.currency(symbol.endsWith(".US") ? "USD" : "JPY");
    c.exchange(symbol.endsWith(".US") ? "SMART" : "TSEJ");
    client.reqContractDetails(id, c);
  }

  @Override
  public void quote(int id, int conId, String currency) {
    assertConnected();
    var c = new Contract();
    c.conid(conId);
    c.secType("STK");
    c.currency(currency);
    c.exchange(currency.equals("USD") ? "SMART" : "TSEJ");
    client.reqMarketDataType(1);
    client.reqMktData(id, c, "", false, false, null);
  }

  @Override
  public void accountFacts(int id, String selectedAccount) {
    assertConnected();
    Order.require(account.equals(selectedAccount), "account_mismatch");
    client.reqAccountSummary(id, "All", "NetLiquidation,SettledCash");
    client.reqPositionsMulti(id, account, "");
  }

  @Override
  public void endQuote(int id) {
    if (client.isConnected()) client.cancelMktData(id);
  }

  @Override
  public void endFacts(int id) {
    if (client.isConnected()) {
      client.cancelAccountSummary(id);
      client.cancelPositionsMulti(id);
    }
  }

  @Override
  public void close() {
    stopped = true;
    client.eDisconnect();
    signal.issueSignal();
  }
}
