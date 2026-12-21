package com.example.expensesnew;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int ORANGE = Color.rgb(204, 111, 72);
    private static final String[] CATEGORIES = {"Еда", "Транспорт", "Развлечения", "Прочее"};
    private final ArrayList<Expense> expenses = new ArrayList<>();
    private final DecimalFormat money = new DecimalFormat("#,##0.00");
    private LinearLayout content;
    private String selectedTab = "Расходы";
    private int tabScrollX;
    private TextView expenseStats;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        loadExpenses();
        buildScreen();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(ORANGE);
        root.setPadding(0, statusBarHeight(), 0, 0);
        root.addView(tabBar());
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Color.rgb(250, 246, 239));
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(24));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        showTab(selectedTab);
    }

    private View tabBar() {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setFillViewport(false);
        scroll.setBackgroundColor(Color.WHITE);

        LinearLayout bar = row();
        bar.setPadding(dp(4), dp(6), dp(4), dp(6));
        bar.setBackgroundColor(Color.WHITE);
        for (String name : new String[]{"Расходы", "Калькулятор", "Погода", "Валюты", "Вопрос-ответ"}) {
            Button tab = button(name, name.equals(selectedTab) ? ORANGE : Color.rgb(91,81,72));
            tab.setTextSize(12);
            tab.setSingleLine(true);
            tab.setHorizontallyScrolling(true);
            tab.setMinWidth(0); tab.setMinimumWidth(0); tab.setMinHeight(0); tab.setMinimumHeight(0);
            tab.setPadding(dp(14), 0, dp(14), 0);
            tab.setOnClickListener(v -> { tabScrollX = scroll.getScrollX(); selectedTab = name; buildScreen(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(44)); lp.setMargins(dp(2), 0, dp(2), 0);
            bar.addView(tab, lp);
        }
        scroll.addView(bar, new HorizontalScrollView.LayoutParams(-2, -2));
        scroll.post(() -> scroll.scrollTo(tabScrollX, 0));
        return scroll;
    }

    private void showTab(String tab) {
        content.removeAllViews();
        switch (tab) {
            case "Калькулятор" -> calculator();
            case "Погода" -> weather();
            case "Валюты" -> currencies();
            case "Вопрос-ответ" -> questionAnswer();
            default -> expenses();
        }
    }

    private void expenses() {
        hero("Трекер расходов", "Добавляйте покупки и следите за статистикой", ORANGE, "💳  ₽");
        EditText amount = input("Сумма, ₽", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        Spinner category = spinner(CATEGORIES);
        EditText description = input("Описание", InputType.TYPE_CLASS_TEXT);
        TextView date = label(today(), 15, Color.DKGRAY); date.setBackground(round(Color.WHITE, 10)); date.setPadding(dp(12), dp(13), dp(12), dp(13));
        date.setOnClickListener(v -> chooseDate(date));
        content.addView(amount, match()); content.addView(category, match()); content.addView(description, match()); content.addView(date, match());
        Button add = button("Добавить расход", ORANGE); add.setOnClickListener(v -> addExpense(amount, category, description, date)); content.addView(add, match());
        addTitle("Статистика");
        TextView stats = label(statistics(expenses), 16, Color.rgb(60, 55, 50)); stats.setPadding(dp(16),dp(14),dp(16),dp(14)); stats.setBackground(round(Color.WHITE, 16)); content.addView(stats, match()); expenseStats = stats;
        addTitle("Фильтр по категории");
        Spinner filter = spinner(join(new String[]{"Все категории"}, CATEGORIES)); content.addView(filter, match());
        LinearLayout list = column(); content.addView(list, match());
        filter.setOnItemSelectedListener(new SimpleItemListener(() -> renderExpenses(list, String.valueOf(filter.getSelectedItem()))));
        renderExpenses(list, "Все категории");
    }

    private void renderExpenses(LinearLayout list, String filter) {
        list.removeAllViews(); addSpace(list, 8);
        boolean found = false;
        for (int i=expenses.size()-1;i>=0;i--) { Expense e=expenses.get(i);
            if (!filter.equals("Все категории") && !filter.equals(e.category)) continue;
            found = true;
            LinearLayout card = column(); card.setGravity(Gravity.CENTER_VERTICAL); card.setPadding(dp(14),dp(12),dp(10),dp(12)); card.setBackground(round(Color.WHITE,14));
            TextView text = label(e.date + "  •  " + e.category + "\n" + e.description, 15, Color.DKGRAY);
            TextView cost = label(money.format(e.amount) + " ₽", 16, ORANGE); cost.setGravity(Gravity.RIGHT);
            LinearLayout details = row();
            details.addView(text, new LinearLayout.LayoutParams(0,-2,1)); details.addView(cost, new LinearLayout.LayoutParams(-2,-2));
            card.addView(details, new LinearLayout.LayoutParams(-1,-2));
            Button delete = button("Удалить", Color.rgb(160,55,45));
            delete.setContentDescription("Удалить расход: " + e.description + ", " + money.format(e.amount) + " ₽");
            delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Удалить расход?")
                .setMessage(e.date + " • " + e.category + "\n" + e.description + "\n" + money.format(e.amount) + " ₽")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (dialog, which) -> {
                    int index = expenses.indexOf(e);
                    if (index < 0) return;
                    expenses.remove(index);
                    if (!saveExpenses()) {
                        expenses.add(index, e);
                        Toast.makeText(this, "Не удалось сохранить удаление", Toast.LENGTH_LONG).show();
                        return;
                    }
                    expenseStats.setText(statistics(expenses));
                    renderExpenses(list, filter);
                    Toast.makeText(this, "Расход удалён", Toast.LENGTH_SHORT).show();
                }).show());
            card.addView(delete, new LinearLayout.LayoutParams(-2,dp(48)));
            list.addView(card, match()); addSpace(list, 8);
        }
        if (!found) list.addView(label("В этой категории пока нет расходов.", 15, Color.GRAY));
    }

    private void addExpense(EditText amount, Spinner category, EditText desc, TextView date) {
        try {
            double sum = Double.parseDouble(amount.getText().toString().replace(',', '.'));
            if (sum <= 0) throw new NumberFormatException();
            expenses.add(new Expense(sum, String.valueOf(category.getSelectedItem()), desc.getText().toString().trim().isEmpty()?"Без описания":desc.getText().toString().trim(), date.getText().toString()));
            saveExpenses(); Toast.makeText(this,"Расход добавлен",Toast.LENGTH_SHORT).show(); buildScreen();
        } catch (Exception e) { amount.setError("Введите сумму больше нуля"); }
    }

    private void calculator() {
        hero("Калькулятор", "Скобки, проценты, корень, степень и факториал", Color.rgb(51,103,153), "🧮");
        EditText display = input("0", InputType.TYPE_CLASS_TEXT); display.setText("0"); display.setTextSize(28); display.setGravity(Gravity.END); content.addView(display, match());
        String[][] keys={{"x^n","√","7","8","9"},{"÷","×","4","5","6"},{"+","−","1","2","3"},{"!","%",",","0","←"},{"(",")","Clear","=",""}};
        for (String[] line: keys) { LinearLayout row=row(); for(String k:line){ Button b=button(k, k.equals("=")?Color.rgb(51,103,153):Color.rgb(91,81,72)); b.setTextSize(17); if(k.isEmpty()) b.setVisibility(View.INVISIBLE); else b.setOnClickListener(v->calcPress(display,k)); row.addView(b,new LinearLayout.LayoutParams(0,dp(52),1)); } content.addView(row,match()); addSpace(content,6); }
    }

    private void calcPress(EditText d, String key) {
        String v=d.getText().toString(); if(v.equals("0") && !key.equals("=")) v="";
        if(key.equals("Clear")) d.setText("0"); else if(key.equals("←")) d.setText(v.length()>0?v.substring(0,v.length()-1):"0");
        else if(key.equals("=")) { try { d.setText(formatResult(new Parser(v).parse())); } catch(Exception e){ d.setText("Ошибка"); } }
        else d.setText(v + switch(key){case "×"->"*";case "÷"->"/";case "−"->"-";case ","->".";case "√"->"sqrt(";case "x^n"->"^";default->key;});
    }

    private void weather() {
        hero("Прогноз погоды", "Актуальные данные из интернета", Color.rgb(86,153,204), "☀️ ☁️");
        EditText city=input("Город",InputType.TYPE_CLASS_TEXT); city.setText("Тель-Авив"); content.addView(city,match());
        LinearLayout cards=column(); Button update=button("Показать прогноз",Color.rgb(51,103,153)); update.setOnClickListener(v->forecast(cards,city.getText().toString())); content.addView(update,match()); content.addView(cards,match()); forecast(cards,"Тель-Авив");
    }

    private void forecast(LinearLayout cards, String city) {
        cards.removeAllViews();
        cards.addView(label("Загружаем актуальный прогноз…", 16, Color.GRAY));
        new Thread(() -> {
            try {
                String place = URLEncoder.encode(city.trim(), "UTF-8");
                JSONObject search = new JSONObject(fetch("https://geocoding-api.open-meteo.com/v1/search?count=1&language=ru&format=json&name=" + place));
                JSONArray places = search.optJSONArray("results");
                if (places == null || places.length() == 0) throw new Exception("Город не найден");
                JSONObject first = places.getJSONObject(0);
                String title = first.optString("name", city) + ", " + first.optString("country", "");
                String api = "https://api.open-meteo.com/v1/forecast?latitude=" + first.getDouble("latitude") + "&longitude=" + first.getDouble("longitude") + "&daily=weather_code,temperature_2m_max,wind_speed_10m_max,relative_humidity_2m_mean&forecast_days=5&timezone=auto";
                JSONObject daily = new JSONObject(fetch(api)).getJSONObject("daily");
                runOnUiThread(() -> renderForecast(cards, title, daily));
            } catch (Exception e) {
                runOnUiThread(() -> { cards.removeAllViews(); cards.addView(label("Не удалось загрузить прогноз. Проверьте интернет и название города.", 16, Color.rgb(160, 55, 45))); });
            }
        }).start();
    }

    private void currencies() {
        hero("Конвертер валют", "Актуальные курсы из интернета", Color.rgb(64,143,101), "💵  ₪");
        EditText amount=input("Сумма",InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL); Spinner from=spinner(new String[]{"USD","EUR","ILS","RUB","GBP"}); Spinner to=spinner(new String[]{"USD","EUR","ILS","RUB","GBP"}); to.setSelection(1);
        content.addView(amount,match()); content.addView(from,match()); content.addView(to,match()); TextView result=label("Результат появится здесь",18,Color.rgb(33,83,59)); result.setGravity(Gravity.CENTER); result.setPadding(8,dp(18),8,dp(18)); result.setBackground(round(Color.rgb(223,240,229),14)); Button convert=button("Конвертировать",Color.rgb(49,128,92)); convert.setOnClickListener(v->convert(amount,from,to,result)); content.addView(convert,match()); content.addView(result,match()); content.addView(label("Курс запрашивается в момент конвертации.",14,Color.GRAY),match());
    }

    private void convert(EditText amount, Spinner from, Spinner to, TextView result) {
        final double value;
        try { value=Double.parseDouble(amount.getText().toString().replace(',','.')); }
        catch(Exception e){amount.setError("Введите корректную сумму"); return;}
        String base=String.valueOf(from.getSelectedItem()), quote=String.valueOf(to.getSelectedItem());
        if(base.equals(quote)){result.setText(money.format(value)+" "+base+" = "+money.format(value)+" "+quote);return;}
        result.setText("Загружаем курс…");
        new Thread(() -> {
            try {
                JSONObject data=new JSONObject(fetch("https://open.er-api.com/v6/latest/"+base));
                if(!"success".equals(data.optString("result"))) throw new Exception("Источник курсов недоступен");
                double rate=data.getJSONObject("rates").getDouble(quote); String date=data.optString("time_last_update_utc", "сегодня");
                runOnUiThread(() -> result.setText(money.format(value)+" "+base+" = "+money.format(value*rate)+" "+quote+"\nКурс на "+date+": 1 "+base+" = "+rate+" "+quote));
            } catch(Exception e) { Log.e("ExpensesNew", "Currency request failed", e); runOnUiThread(() -> result.setText("Не удалось загрузить курс. Проверьте интернет.")); }
        }).start();
    }

    private void renderForecast(LinearLayout cards, String title, JSONObject daily) {
        cards.removeAllViews(); cards.addView(label(title, 18, Color.rgb(45,70,95))); addSpace(cards, 8);
        JSONArray dates=daily.optJSONArray("time"), codes=daily.optJSONArray("weather_code"), temps=daily.optJSONArray("temperature_2m_max"), winds=daily.optJSONArray("wind_speed_10m_max"), humidity=daily.optJSONArray("relative_humidity_2m_mean");
        for(int i=0; dates!=null && i<dates.length(); i++) {
            String text=dates.optString(i)+"\n"+weatherName(codes.optInt(i))+"  •  "+money.format(temps.optDouble(i))+" °C\nВетер: "+money.format(winds.optDouble(i))+" м/с    Влажность: "+money.format(humidity.optDouble(i))+"%";
            TextView item=label(text,16,Color.rgb(45,70,95)); item.setPadding(dp(16),dp(14),dp(16),dp(14)); item.setBackground(round(Color.WHITE,16)); cards.addView(item,match()); addSpace(cards,8);
        }
    }

    private String weatherName(int code) { if(code==0)return "Ясно"; if(code<=3)return "Облачно"; if(code<=48)return "Туман"; if(code<=67)return "Дождь"; if(code<=77)return "Снег"; if(code<=82)return "Ливень"; return "Гроза"; }
    private String fetch(String address) throws Exception { HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection(); c.setConnectTimeout(10000); c.setReadTimeout(10000); c.setRequestProperty("Accept", "application/json"); try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream()))){StringBuilder text=new StringBuilder(); String line; while((line=r.readLine())!=null)text.append(line); return text.toString();} finally {c.disconnect();} }

    private void questionAnswer() {
        hero("Вопрос-ответ", "Введите вопрос — найдём актуальную информацию в Google", Color.rgb(76,104,177), "🔎");
        TextView help=label("Поиск откроет результаты Google: новости, справки, адреса и другие свежие источники.",16,Color.DKGRAY); help.setPadding(dp(14),dp(14),dp(14),dp(14)); help.setBackground(round(Color.WHITE,14)); content.addView(help,match());
        EditText question=input("Введите вопрос",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES); question.setSingleLine(false); question.setMinLines(2); content.addView(question,match());
        Button search=button("Найти в Google",Color.rgb(76,104,177)); search.setOnClickListener(v->{String q=question.getText().toString().trim(); if(q.isEmpty()){question.setError("Введите вопрос");return;} showGoogleResults(q);}); content.addView(search,match());
    }

    private void showGoogleResults(String query) {
        LinearLayout root=column(); root.setBackgroundColor(Color.WHITE); root.setPadding(dp(12), statusBarHeight(), dp(12), dp(12));
        Button back=button("← Новый вопрос", Color.rgb(76,104,177)); back.setOnClickListener(v->buildScreen()); root.addView(back, new LinearLayout.LayoutParams(-1, dp(48)));
        WebView results=new WebView(this); results.getSettings().setJavaScriptEnabled(true); results.getSettings().setDomStorageEnabled(true); results.setWebViewClient(new WebViewClient()); results.loadUrl("https://www.google.com/search?q="+Uri.encode(query)); root.addView(results, new LinearLayout.LayoutParams(-1, 0, 1)); setContentView(root);
    }

    private void hero(String title,String subtitle,int color,String icon){ LinearLayout card=column(); card.setPadding(dp(20),dp(18),dp(20),dp(18)); card.setBackground(round(color,22)); TextView t=label(title+"   "+icon,27,Color.WHITE); TextView s=label(subtitle,14,Color.WHITE); card.addView(t);card.addView(s);content.addView(card,match());addSpace(content,12); }
    private void addTitle(String text){ TextView t=label(text,20,Color.rgb(60,55,50)); t.setPadding(0,dp(16),0,dp(8));content.addView(t); }
    private EditText input(String hint,int type){ EditText e=new EditText(this);e.setHint(hint);e.setTextSize(16);e.setInputType(type);e.setPadding(dp(14),dp(8),dp(14),dp(8));e.setBackground(round(Color.WHITE,12)); LinearLayout.LayoutParams p=match();p.setMargins(0,0,0,dp(8));e.setLayoutParams(p);return e; }
    private Spinner spinner(String[] values){ Spinner s=new Spinner(this);s.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values));s.setBackground(round(Color.WHITE,12));LinearLayout.LayoutParams p=match();p.setMargins(0,0,0,dp(8));s.setLayoutParams(p);return s; }
    private Button button(String text,int color){ Button b=new Button(this);b.setText(text);b.setTextColor(Color.WHITE);b.setTextSize(15);b.setAllCaps(false);b.setBackground(round(color,12));return b; }
    private TextView label(String text,float size,int color){TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);return v;}
    private LinearLayout row(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.HORIZONTAL);return v;} private LinearLayout column(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;} private LinearLayout.LayoutParams match(){return new LinearLayout.LayoutParams(-1,-2);} private void addSpace(LinearLayout l,int h){View v=new View(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(h)));} private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);} private GradientDrawable round(int c,int r){GradientDrawable g=new GradientDrawable();g.setColor(c);g.setCornerRadius(dp(r));return g;} private int statusBarHeight(){int id=getResources().getIdentifier("status_bar_height","dimen","android");return id>0?getResources().getDimensionPixelSize(id):dp(24);}
    private String today(){return new SimpleDateFormat("dd.MM.yyyy",Locale.getDefault()).format(new Date());} private void chooseDate(TextView field){Calendar c=Calendar.getInstance();new DatePickerDialog(this,(v,y,m,d)->field.setText(String.format(Locale.getDefault(),"%02d.%02d.%04d",d,m+1,y)),c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show();}
    private String[] join(String[] a,String[] b){String[] c=new String[a.length+b.length];System.arraycopy(a,0,c,0,a.length);System.arraycopy(b,0,c,a.length,b.length);return c;}
    private String statistics(ArrayList<Expense> list){double total=0;for(Expense e:list)total+=e.amount;return "Всего потрачено: "+money.format(total)+" ₽\nСредний чек: "+money.format(list.isEmpty()?0:total/list.size())+" ₽\nЗаписей: "+list.size();}
    private boolean saveExpenses(){try{JSONArray array=new JSONArray();for(Expense e:expenses)array.put(e.json());return getPreferences(Context.MODE_PRIVATE).edit().putString("expenses",array.toString()).commit();}catch(Exception ignored){return false;}}
    private void loadExpenses(){try{String text=getPreferences(Context.MODE_PRIVATE).getString("expenses","");if(!text.isEmpty()){JSONArray a=new JSONArray(text);for(int i=0;i<a.length();i++)expenses.add(new Expense(a.getJSONObject(i)));}if(text.isEmpty()){expenses.add(new Expense(780.50,"Еда","Продукты",today()));expenses.add(new Expense(120,"Транспорт","Метро",today()));saveExpenses();}}catch(Exception ignored){}}
    private String formatResult(double d){return Math.rint(d)==d?String.valueOf((long)d):new DecimalFormat("0.########").format(d);}
    private static class Expense {double amount;String category,description,date;Expense(double a,String c,String d,String dt){amount=a;category=c;description=d;date=dt;}Expense(JSONObject j)throws Exception{amount=j.getDouble("a");category=j.getString("c");description=j.getString("d");date=j.getString("dt");}JSONObject json()throws Exception{return new JSONObject().put("a",amount).put("c",category).put("d",description).put("dt",date);}}
    private static class SimpleItemListener implements android.widget.AdapterView.OnItemSelectedListener {final Runnable action;SimpleItemListener(Runnable a){action=a;}public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){action.run();}public void onNothingSelected(android.widget.AdapterView<?> p){}}
    private static class Parser {final String s;int p;Parser(String s){this.s=s.replace(" ","");}double parse(){double v=expr();if(p!=s.length())throw new RuntimeException();return v;}double expr(){double v=term();while(p<s.length()&&(s.charAt(p)=='+'||s.charAt(p)=='-')){char o=s.charAt(p++);v=o=='+'?v+term():v-term();}return v;}double term(){double v=power();while(p<s.length()&&(s.charAt(p)=='*'||s.charAt(p)=='/')){char o=s.charAt(p++);double r=power();v=o=='*'?v*r:v/r;}return v;}double power(){double v=unary();if(p<s.length()&&s.charAt(p)=='^'){p++;v=Math.pow(v,power());}return v;}double unary(){if(s.startsWith("sqrt(",p)){p+=5;double v=expr();if(p>=s.length()||s.charAt(p++)!=')')throw new RuntimeException();return Math.sqrt(v);}if(p<s.length()&&s.charAt(p)=='-'){p++;return-unary();}double v=primary();while(p<s.length()&&(s.charAt(p)=='!'||s.charAt(p)=='%')){char o=s.charAt(p++);if(o=='%')v/=100;else{if(v<0||v!=Math.rint(v)||v>170)throw new RuntimeException();double f=1;for(int i=2;i<=v;i++)f*=i;v=f;}}return v;}double primary(){if(p<s.length()&&s.charAt(p)=='('){p++;double v=expr();if(p>=s.length()||s.charAt(p++)!=')')throw new RuntimeException();return v;}int st=p;while(p<s.length()&&(Character.isDigit(s.charAt(p))||s.charAt(p)=='.'))p++;if(st==p)throw new RuntimeException();return Double.parseDouble(s.substring(st,p));}}
}
