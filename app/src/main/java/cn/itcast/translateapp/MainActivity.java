package cn.itcast.translateapp;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class MainActivity extends AppCompatActivity{

    EditText editText;
    EditText favoriteText;
    TextView tvResult;
    MyThread myThread;
    String strResultJson;
    String strResult = "";
    MyHandler myhandler;

    Button wordButton;
    Button favoriteButton;
    SQLiteDatabase db;
    ContentValues values;
    MyHelper myHelper;
    String word="";
    int time=0;

    Button collectButton;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        editText=findViewById(R.id.WordText);
        favoriteText=findViewById(R.id.FavoriteText);
        tvResult=findViewById(R.id.ResultText);
        wordButton=findViewById(R.id.button1);
        favoriteButton=findViewById(R.id.button2);
//        wordButton.setOnClickListener(this);
//        favoriteButton.setOnClickListener(this);

        myhandler=new MyHandler();
        myHelper = new MyHelper(this);
        init();
    }

    private void init(){
        collectButton=findViewById(R.id.button3);
        collectButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent=new Intent(MainActivity.this,PageMainActivity.class);
                startActivity(intent);
            }
        });
    }

    public void onClickTranstrate(View view) {
        if(editText.getText().toString().equals("")) {
            Toast.makeText(this, "输入单词不能为空", Toast.LENGTH_SHORT).show();
        }
        else {
            myThread = new MyThread(); //创建新线程处理请求
            myThread.start();  // 启动线程
        }
    }

    private String jsonToPlainText(String strJson){
        try {
            JSONObject jsonObj  =  new JSONObject(strJson); //第一层是对象
            String strRespBody= jsonObj.optString("data");

            jsonObj = new JSONObject(strRespBody);
            String strList = jsonObj.optString("entries");

            JSONArray jsonArray=new JSONArray(strList);
            String textList = "";
            String entry="";
            for(int i=0;i<jsonArray.length();i++){
                JSONObject textObj= jsonArray.getJSONObject(i);
                textList=textObj.optString("explain");
                entry=textObj.optString("entry");
            }
            strResult=textList;
            word=entry;
        } catch (JSONException e) {
            e.printStackTrace();
        }

        db = myHelper.getWritableDatabase();//获取可读写SQLiteDatabse对象
        values = new ContentValues();        //创建ContentValues对象
        values.put("word", word);             //将数据添加到ContentValues对象
        values.put("translate", strResult);
        values.put("time",time);
        db.insert("information", null, values);
        db.close();
        return  strResult;
    }

    public void onClickShow(View view) {
        Cursor cursor;
        String wordQuery = favoriteText.getText().toString();
        db = myHelper.getReadableDatabase();
        // 构造正确的条件表达式，使用占位符?
        String selection = "Word =?";
        // 将wordQuery的值放入数组，作为参数对应占位符?
        String[] selectionArgs = {wordQuery};
        if (wordQuery.isEmpty()) {
            cursor = db.query("information", null, null, null, null, null, null);
        }
        else {
            cursor = db.query("information", null, selection, selectionArgs, null, null, null);
        }
        if (cursor.getCount() == 0) {
            tvResult.setText("");
            Toast.makeText(this, "没有数据", Toast.LENGTH_SHORT).show();
        } else {
            cursor.moveToFirst();
            tvResult.setText("单词 :  " + cursor.getString(1) + "\n"+ "翻译 :  " +
                            cursor.getString(2)+"\n"
            );
        }
        while (cursor.moveToNext()) {
            tvResult.append("\n" + "单词 :  " + cursor.getString(1) +"\n"+
                    "释义 :  " + cursor.getString(2) );
        }
        cursor.close();
        db.close();
    }

    class MyThread extends  Thread{
        @Override
        public void run() {
            super.run();
            try {
                // 定义请求URL和参数
                String url ="https://dict.youdao.com/suggest";
                String subject = editText.getText().toString();
                // 对参数进行URL编码
                String encodedSubject = URLEncoder.encode(subject, StandardCharsets.UTF_8.toString());
                // 构建完整的请求URL
                String requestUrl = url + "?q=" + encodedSubject+"&num=1&doctype=json";
                // 创建URL对象
                URL obj = new URL(requestUrl);
                // 打开连接
                HttpURLConnection con = (HttpURLConnection) obj.openConnection();
                // 设置请求方法为GET
                con.setRequestMethod("POST");
                // 设置请求头，指定接受的数据类型
                con.setRequestProperty("Accept", "application/json");
                // 发送请求
                int responseCode = con.getResponseCode(); //会隐式触发与服务器的连接
                // 读取响应
                BufferedReader in = new BufferedReader(new InputStreamReader(con.getInputStream()));
                String inputLine;
                StringBuilder response = new StringBuilder();
                while ((inputLine = in.readLine()) != null) {
                    response.append(inputLine);
                }
                in.close();
                // 修改结果字符串，
                strResultJson = response.toString();
                // 发消息通知主线程更新输出TextView--线程间通信问题
                Message msg = myhandler.obtainMessage(); //从消息池中获取一个消息（避免反复新建释放）
                msg.what = 999; // 消息分类码
                myhandler.sendMessage(msg); //发送消息到MessageQueue
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    class MyHandler extends Handler {
        @Override
        public void handleMessage(Message msg) {
            super.handleMessage(msg);
            if (msg.what == 999){ //如果消息类别码是999，则更新TextView
                String strResult = jsonToPlainText(strResultJson);
                Log.i("what",strResult);
                tvResult.setText(strResult);
            }
        }
    }

    static class MyHelper extends SQLiteOpenHelper {
        public MyHelper(Context context) {
            super(context, "favorite.db", null, 1);
        }
        @Override
        public void onCreate(SQLiteDatabase db) {
            db.execSQL("CREATE TABLE information(_id INTEGER PRIMARY KEY AUTOINCREMENT, word VARCHAR(20), translate VARCHAR(200), time INT)");
        }
        @Override
        public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        }
    }
}