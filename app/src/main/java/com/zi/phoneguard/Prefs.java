package com.zi.phoneguard;
import android.content.Context;
import android.content.SharedPreferences;
public class Prefs {
    private final SharedPreferences sp;
    public Prefs(Context c){ sp = c.getSharedPreferences("guard", Context.MODE_PRIVATE); }
    public void save(String email, String appPassword){
        sp.edit().putString("email", email.trim()).putString("pw", appPassword.replaceAll("\\s", "")).apply();
    }
    public String email(){ return sp.getString("email",""); }
    public String pw(){ return sp.getString("pw",""); }
    public boolean ready(){ return !email().isEmpty() && !pw().isEmpty(); }
    public void setLast(String result){ sp.edit().putString("last", result).apply(); }
    public String last(){ return sp.getString("last", ""); }
}
