
package com.crio.warmup.stock.portfolio;

import static java.time.temporal.ChronoUnit.DAYS;
import static java.time.temporal.ChronoUnit.SECONDS;

import com.crio.warmup.stock.dto.AnnualizedReturn;
import com.crio.warmup.stock.dto.Candle;
import com.crio.warmup.stock.dto.PortfolioTrade;
import com.crio.warmup.stock.dto.TiingoCandle;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.springframework.web.client.RestTemplate;

public class PortfolioManagerImpl implements PortfolioManager {
  RestTemplate restTemplate;




  // Caution: Do not delete or modify the constructor, or else your build will break!
  // This is absolutely necessary for backward compatibility
  protected PortfolioManagerImpl(RestTemplate restTemplate) {
    this.restTemplate = restTemplate;
  }


  //TODO: CRIO_TASK_MODULE_REFACTOR
  // 1. Now we want to convert our code into a module, so we will not call it from main anymore.
  //    Copy your code from Module#3 PortfolioManagerApplication#calculateAnnualizedReturn
  //    into #calculateAnnualizedReturn function here and ensure it follows the method signature.
  // 2. Logic to read Json file and convert them into Objects will not be required further as our
  //    clients will take care of it, going forward.

  // Note:
  // Make sure to exercise the tests inside PortfolioManagerTest using command below:
  // ./gradlew test --tests PortfolioManagerTest

  //CHECKSTYLE:OFF
  @Override
  public List<AnnualizedReturn> calculateAnnualizedReturn(List<PortfolioTrade> portfolioTrades,
  LocalDate endDate) {
  List<AnnualizedReturn> result = new ArrayList<>();

  for(PortfolioTrade trade: portfolioTrades) {
    try {
    List<Candle> stockData = getStockQuote(trade.getSymbol(), trade.getPurchaseDate(), endDate);
    
    Candle startDayInfo = stockData.get(0);
    Candle endDayInfo = stockData.get(stockData.size() - 1);
    // LocalDate actualEndDate = .getDate();
    AnnualizedReturn ar = getAnnualizedReturn(endDayInfo.getDate(), trade, startDayInfo.getOpen(), endDayInfo.getClose());
    result.add(ar);
    } catch (JsonProcessingException e) {
      result.add(new AnnualizedReturn(trade.getSymbol(), Double.NaN, Double.NaN));
    }
  }

  // Collections.sort(result, (a, b)->Double.compare(b.getAnnualizedReturn(), a.getAnnualizedReturn()));
  Collections.sort(result, getComparator());

    
 return result;
  }

  public static AnnualizedReturn getAnnualizedReturn(LocalDate endDate,
      PortfolioTrade trade, Double buyPrice, Double sellPrice) {
        // Math ma = new Math();
        long days = ChronoUnit.DAYS.between(trade.getPurchaseDate(), endDate);
        Double years = days / 365.25;
        Double profit = sellPrice - buyPrice;

        Double abRe = profit / buyPrice; // Hold period return aka absolute return
        Double anRe = Math.pow((1+abRe), (1/years))-1;

      return new AnnualizedReturn(trade.getSymbol(), anRe, abRe);
  }


  private Comparator<AnnualizedReturn> getComparator() {
    return Comparator.comparing(AnnualizedReturn::getAnnualizedReturn).reversed();
  }

  //CHECKSTYLE:OFF

  // TODO: CRIO_TASK_MODULE_REFACTOR
  //  Extract the logic to call Tiingo third-party APIs to a separate function.
  //  Remember to fill out the buildUri function and use that.


  public List<Candle> getStockQuote(String symbol, LocalDate from, LocalDate to)
      throws JsonProcessingException {
        if(to.isBefore(from)) throw new RuntimeException();

        String url = buildUri(symbol, from, to);

        TiingoCandle[] stocksInfo = restTemplate.getForObject(url, TiingoCandle[].class);

        List<Candle> requiredData = Arrays.asList(stocksInfo);
      
        return stocksInfo == null ? new ArrayList<Candle>() : requiredData;
  }

  protected String buildUri(String symbol, LocalDate startDate, LocalDate endDate) {
    String token = "58e8d665b828a9d4ced676a7bb325720ecccfa12";
    String uriTemplate = "https://api.tiingo.com/tiingo/daily/$SYMBOL/prices?"
            + "startDate=$STARTDATE&endDate=$ENDDATE&token=$APIKEY";
      
    String url = uriTemplate.replace("$APIKEY", token)
    .replace("$SYMBOL", symbol)
    .replace("$STARTDATE", startDate.toString())
    .replace("$ENDDATE", endDate.toString());
            
    return url;
  }
}