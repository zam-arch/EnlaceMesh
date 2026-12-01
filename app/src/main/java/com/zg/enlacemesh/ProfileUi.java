package com.zg.enlacemesh;

import android.app.AlertDialog;
import android.content.*;
import android.graphics.Typeface;
import android.view.*;
import android.widget.*;
import java.util.Locale;

/** Local profile settings. Only an explicit share action exports a name. */
final class ProfileUi {
    final MainActivity a;
    final ScrollView view;
    final TextView avatar,name,about,id;
    ProfileUi(MainActivity a){
        this.a=a;view=new ScrollView(a);view.setFillViewport(true);
        LinearLayout body=a.vertical();body.setPadding(a.dp(20),a.dp(16),a.dp(20),a.dp(20));view.addView(body);
        avatar=a.txt("?",36,a.ACCENT);avatar.setGravity(Gravity.CENTER);avatar.setBackground(a.round(a.PANEL,60));LinearLayout.LayoutParams av=new LinearLayout.LayoutParams(a.dp(104),a.dp(104));av.gravity=Gravity.CENTER_HORIZONTAL;body.addView(avatar,av);
        name=a.txt("Configura tu perfil",23,a.TEXT);name.setTypeface(null,Typeface.BOLD);name.setGravity(Gravity.CENTER);name.setPadding(0,a.dp(12),0,a.dp(4));body.addView(name);
        about=a.txt("Añade una descripción",15,a.MUTED);about.setGravity(Gravity.CENTER);body.addView(about);
        Button edit=a.btn("Editar perfil",true);edit.setOnClickListener(v->edit());add(body,edit,16);
        TextView label=a.txt("IDENTIDAD MESH",12,a.ACCENT);label.setPadding(0,a.dp(24),0,a.dp(6));body.addView(label);
        id=a.txt("Identidad no disponible",16,a.TEXT);id.setTextIsSelectable(true);body.addView(id);
        TextView explanation=a.txt("Tu identidad no cambia al editar tu nombre. No necesitas número de teléfono ni cuenta.",14,a.MUTED);add(body,explanation,8);
        Button code=a.btn("Mi código público",false);code.setOnClickListener(v->a.showIdentity());add(body,code,12);
        Button share=a.btn("Compartir tarjeta de contacto",false);share.setOnClickListener(v->share());add(body,share,8);
        TextView privacy=a.txt("PRIVACIDAD",12,a.ACCENT);privacy.setPadding(0,a.dp(24),0,a.dp(6));body.addView(privacy);
        body.addView(a.txt("Tu nombre y descripción se guardan en este dispositivo. La tarjeta comparte el nombre y el código solo cuando tú lo eliges. La descripción no sale del teléfono. El nombre no está verificado; tus contactos pueden poner su propio alias.",14,a.MUTED));
        TextView version=a.txt("Enlace Mesh · v0.3.0 · Sin Internet obligatorio",12,a.MUTED);add(body,version,24);
    }
    void add(LinearLayout parent,View child,int top){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=a.dp(top);parent.addView(child,p);}
    String savedName(){return a.store==null?"":a.store.prefs.getString("profile_name","");}
    void refresh(){String n=savedName();String d=a.store==null?"":a.store.prefs.getString("profile_about","");avatar.setText(ProfileCard.initial(n));name.setText(n.isEmpty()?"Configura tu perfil":n);about.setText(d.isEmpty()?"Añade una descripción":d);id.setText(a.store==null?"Identidad no disponible":"ID · "+Mesh.shortId(a.store.identity.getPublic()));}
    void edit(){if(a.store==null){Toast.makeText(a,"Identidad no disponible",Toast.LENGTH_SHORT).show();return;}LinearLayout fields=a.vertical();fields.setPadding(a.dp(20),0,a.dp(20),0);
        fields.addView(a.txt("Nombre visible (opcional)",14,a.MUTED));EditText n=new EditText(a);n.setSingleLine(true);n.setHint("Tu nombre");n.setText(savedName());fields.addView(n);
        fields.addView(a.txt("Acerca de mí (solo local)",14,a.MUTED));EditText d=new EditText(a);d.setSingleLine(true);d.setHint("Disponible por Mesh");d.setText(a.store.prefs.getString("profile_about",""));fields.addView(d);
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Editar mi perfil").setView(fields).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",null).create();dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(w->{String nn,dd;try{nn=ProfileCard.clean(n.getText().toString(),ProfileCard.NAME_MAX);}catch(IllegalArgumentException ex){n.setError(ex.getMessage());return;}try{dd=ProfileCard.clean(d.getText().toString(),ProfileCard.ABOUT_MAX);}catch(IllegalArgumentException ex){d.setError(ex.getMessage());return;}if(!a.store.prefs.edit().putString("profile_name",nn).putString("profile_about",dd).commit()){Toast.makeText(a,"No se pudo guardar",Toast.LENGTH_LONG).show();return;}refresh();a.refreshHomeHeader();dialog.dismiss();}));dialog.show();
    }
    void share(){if(a.store==null)return;String card=ProfileCard.encode(a.store.identity.getPublic(),savedName());new AlertDialog.Builder(a).setTitle("Compartir tarjeta").setMessage("Se compartirá tu código público"+(savedName().isEmpty()?".":" y el nombre que elegiste. No incluye la descripción ni la clave privada.")).setNegativeButton("Cancelar",null).setNeutralButton("Copiar",(d,w)->((android.content.ClipboardManager)a.getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Tarjeta Enlace Mesh",card))).setPositiveButton("Compartir",(d,w)->{Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,card);a.startActivity(Intent.createChooser(i,"Compartir tarjeta"));}).show();}
}
