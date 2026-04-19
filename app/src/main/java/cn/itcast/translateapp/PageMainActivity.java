package cn.itcast.translateapp;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class PageMainActivity extends AppCompatActivity{
    private RecyclerView recyclerView;
    private HomeAdapter adapter;
    private List<String> word;
    private List<String> time;
    private List<String> translate;
    SQLiteDatabase db;
    int updateTime;
    String updateWord;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_page_main);
        recyclerView=findViewById(R.id.id_recyclerview);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        word=new ArrayList<>();
        time=new ArrayList<>();
        translate=new ArrayList<>();

        start();
    }

    public void start(){
        Cursor cursor;

        MainActivity.MyHelper myHelper= new MainActivity.MyHelper(this);
        db = myHelper.getReadableDatabase();//获取可读写SQLiteDatabse对象

        cursor = db.query("information", null, null, null, null, null, null);
        cursor.moveToFirst();
        do {
            word.add(cursor.getString(1));
            Log.i("words", "单词");
            translate.add("释义：" + cursor.getString(2));
            if (cursor.getString(3).equals("0"))
                time.add("熟练度：陌生");
            else if (cursor.getString(3).equals("1"))
                time.add("熟练度：理解");
            else
                time.add("熟练度：熟悉");
        } while (cursor.moveToNext());
        cursor.close();
        db.close();

        adapter = new HomeAdapter();
        recyclerView.setAdapter(adapter);
    }

    public void onClickByUpdate(View view) {
        MainActivity.MyHelper myHelper= new MainActivity.MyHelper(this);
        db = myHelper.getWritableDatabase();
        ContentValues values=new ContentValues();
        values.put("time",updateTime);
        db.update("information", values, "word=?",
                new String[]{updateWord}); // 更新并得到行数
        Toast.makeText(this, "熟练度已修改", Toast.LENGTH_SHORT).show();
        db.close();
        Intent intent = getIntent();
        finish();
        startActivity(intent);
        start();
    }

    class HomeAdapter extends RecyclerView.Adapter<HomeAdapter.MyViewHolder> {
        @Override
        public MyViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            MyViewHolder holder = new MyViewHolder(LayoutInflater.from(PageMainActivity.this).inflate(
                    R.layout.recycler_item, parent, false));
            return holder;
        }

        @Override
        public void onBindViewHolder(MyViewHolder holder, int position) {
            holder.name.setText(word.get(position));
            holder.introduce.setText(translate.get(position));
            holder.time.setText(time.get(position));
        }
        @Override
        public int getItemCount() {
            return word.size();
        }
        class MyViewHolder extends RecyclerView.ViewHolder {
            TextView name;
            TextView introduce;
            TextView time;
            LinearLayout bg;
            Button button;
            RadioGroup radioGroup;
            public MyViewHolder(View view) {
                super(view);
                name = view.findViewById(R.id.word);
                introduce = view.findViewById(R.id.translate);
                time=view.findViewById(R.id.time);
                bg=view.findViewById(R.id.bg);
                button=view.findViewById(R.id.update);
                radioGroup=view.findViewById(R.id.group_divider);

                radioGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(RadioGroup radioGroup, int i) {
                        if(i==R.id.firstTime)
                            updateTime=0;
                        else if(i==R.id.secondTime)
                            updateTime=1;
                        else
                            updateTime=2;
                        updateWord=name.getText().toString();
                    }
                });

            }
        }
    }
}