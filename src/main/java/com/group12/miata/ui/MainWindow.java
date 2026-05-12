package com.group12.miata.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import com.group12.miata.engine.Direction;
import com.group12.miata.engine.GameEngine;
import com.group12.miata.engine.GameSpeed;
import com.group12.miata.engine.TrafficLightBuildResult;
import com.group12.miata.engine.TrafficLightManager;
import com.group12.miata.logic.economy.Econ;
import com.group12.miata.logic.economy.EconManager;
import com.group12.miata.logic.garage.FleetManager;
import com.group12.miata.logic.garage.GarageClass;
import com.group12.miata.logic.industries.Industry;
import com.group12.miata.logic.city.City;
import com.group12.miata.logic.transport.BusStop;
import com.group12.miata.logic.transport.CargoType;
import com.group12.miata.logic.transport.FreightStop;
import com.group12.miata.logic.transport.FreightType;
import com.group12.miata.logic.transport.Stop;
import com.group12.miata.logic.transport.StopManager;
import com.group12.miata.logic.vehicles.BaseVehicle;
import com.group12.miata.logic.vehicles.Vehicle;
import com.group12.miata.logic.vehicles.VehicleModels;
import com.group12.miata.logic.vehicles.VehicleType;
import com.group12.miata.map.BuildResult;
import com.group12.miata.map.GameMap;
import com.group12.miata.map.TileType;
import com.group12.miata.persistence.SaveService;
import java.nio.file.Path;

public class MainWindow extends JFrame {

    private final GameEngine engine;
    private final GameMap map;
    private final Econ economy;
    private final EconManager econManager;
    private final FleetManager fleetManager;
    private final StopManager stopManager;
    private final TrafficLightManager trafficLightManager;
    private MapPanel mapPanel;
    private JScrollPane mapScroll;

    private static final int ROAD_COST = 100;
    private static final int TL_COST = 500;
    private static final int GARAGE_COST = 2000;

    private JLabel statusLabel, fundsLabel, speedLabel, tickLabel, fleetInfoLabel, tileInfoLabel, vehicleDetailLabel;
    private JComboBox<String> buyCombo;
    private JComboBox<String> vehicleCombo;
    private final List<Stop> pendingRoute = new ArrayList<>();
    private int lastVehicleCount = -1;

    private JButton roadBtn, busStopBtn, freightBtn, routeBtn, inspectBtn, tlBtn, garageBtn;
    private MapPanel.ClickMode currentMode = MapPanel.ClickMode.BUILD_ROAD;

    private static final Color BG = new Color(24,27,32), PANEL = new Color(34,39,46), CARD = new Color(43,49,58);
    private static final Color TEXT = new Color(235,238,243), MUTED = new Color(160,168,178), ACCENT = new Color(230,178,89);
    private static final Color GREEN = new Color(80,200,120), RED = new Color(220,80,70);

    public MainWindow(GameEngine engine, GameMap map, Econ economy) {
        this.engine = engine; this.map = map; this.economy = economy;
        this.econManager = (economy instanceof EconManager) ? (EconManager) economy : null;
        this.trafficLightManager = engine.getTrafficLightManager();
        this.fleetManager = engine.getFleetManager();
        this.stopManager = engine.getStopManager();

        setTitle("Miata Transport Tycoon"); setSize(1250, 880);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null); setLayout(new BorderLayout());
        getContentPane().setBackground(BG);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildToolbar(), BorderLayout.WEST);

        mapPanel = new MapPanel(map, engine, fleetManager);
        mapPanel.setTrafficLightManager(trafficLightManager);
        mapPanel.setExternalClickHandler(this::onMapClick);
        mapScroll = new JScrollPane(mapPanel);
        mapScroll.setBorder(new EmptyBorder(6,0,6,0));
        mapScroll.getViewport().setBackground(BG);
        add(mapScroll, BorderLayout.CENTER);
        add(buildSidebar(), BorderLayout.EAST);
        add(buildStatusBar(), BorderLayout.SOUTH);

        new Timer(300, e -> refresh()).start();
        setMode(MapPanel.ClickMode.BUILD_ROAD);
    }

    private JPanel buildHeader() {
        JPanel h = new JPanel(new BorderLayout()); h.setBackground(PANEL); h.setBorder(new EmptyBorder(8,16,8,16));
        JLabel title = new JLabel("MIATA TRANSPORT TYCOON"); title.setForeground(ACCENT); title.setFont(new Font("SansSerif",Font.BOLD,18));
        JPanel r = new JPanel(new FlowLayout(FlowLayout.RIGHT,8,0)); r.setOpaque(false);
        fundsLabel = new JLabel("$10,000"); fundsLabel.setForeground(GREEN); fundsLabel.setFont(new Font("SansSerif",Font.BOLD,15));
        tickLabel = new JLabel("Tick: 0"); tickLabel.setForeground(MUTED); tickLabel.setFont(new Font("SansSerif",Font.PLAIN,11));
        JButton p=sBtn("⏸"),x1=sBtn("1x"),x2=sBtn("2x"),x3=sBtn("3x"),sv=sBtn("Save"),ld=sBtn("Load");
        p.addActionListener(e->{engine.setSpeed(GameSpeed.PAUSE);speedLabel.setText("Paused");});
        x1.addActionListener(e->{engine.setSpeed(GameSpeed.NORMAL);speedLabel.setText("1x");});
        x2.addActionListener(e->{engine.setSpeed(GameSpeed.FAST);speedLabel.setText("2x");});
        x3.addActionListener(e->{engine.setSpeed(GameSpeed.VERY_FAST);speedLabel.setText("3x");});
        sv.addActionListener(e->doSave()); ld.addActionListener(e->doLoad());
        speedLabel = new JLabel("1x"); speedLabel.setForeground(TEXT); speedLabel.setFont(new Font("SansSerif",Font.BOLD,12));
        r.add(fundsLabel);r.add(tickLabel);r.add(p);r.add(x1);r.add(x2);r.add(x3);r.add(speedLabel);r.add(sv);r.add(ld);
        h.add(title,BorderLayout.WEST); h.add(r,BorderLayout.EAST); return h;
    }

    private JPanel buildToolbar() {
        JPanel tb = new JPanel(); tb.setLayout(new BoxLayout(tb,BoxLayout.Y_AXIS)); tb.setBackground(PANEL);
        tb.setBorder(new EmptyBorder(10,5,10,5)); tb.setPreferredSize(new Dimension(80,0));
        tb.add(tLabel("BUILD"));tb.add(Box.createVerticalStrut(5));
        roadBtn=tBtn("Road $"+ROAD_COST);tlBtn=tBtn("T-Light");garageBtn=tBtn("Garage");
        roadBtn.addActionListener(e->setMode(MapPanel.ClickMode.BUILD_ROAD));
        tlBtn.addActionListener(e->setMode(MapPanel.ClickMode.PLACE_TRAFFIC_LIGHT));
        garageBtn.addActionListener(e->setMode(MapPanel.ClickMode.PLACE_GARAGE));
        tb.add(roadBtn);tb.add(Box.createVerticalStrut(3));tb.add(tlBtn);tb.add(Box.createVerticalStrut(3));tb.add(garageBtn);
        tb.add(Box.createVerticalStrut(10));tb.add(tLabel("STOPS"));tb.add(Box.createVerticalStrut(5));
        busStopBtn=tBtn("Bus Stp");freightBtn=tBtn("Freight");routeBtn=tBtn("Route");
        busStopBtn.addActionListener(e->setMode(MapPanel.ClickMode.PLACE_BUS_STOP));
        freightBtn.addActionListener(e->setMode(MapPanel.ClickMode.PLACE_FREIGHT_STOP));
        routeBtn.addActionListener(e->setMode(MapPanel.ClickMode.ADD_ROUTE_POINT));
        tb.add(busStopBtn);tb.add(Box.createVerticalStrut(3));tb.add(freightBtn);tb.add(Box.createVerticalStrut(3));tb.add(routeBtn);
        tb.add(Box.createVerticalStrut(10));tb.add(tLabel("VIEW"));tb.add(Box.createVerticalStrut(5));
        inspectBtn=tBtn("Inspect");inspectBtn.addActionListener(e->setMode(MapPanel.ClickMode.INSPECT));
        tb.add(inspectBtn); return tb;
    }

    private JScrollPane buildSidebar() {
        JPanel sb = new JPanel(); sb.setBackground(BG); sb.setLayout(new BoxLayout(sb,BoxLayout.Y_AXIS)); sb.setBorder(new EmptyBorder(8,5,8,8));

        // Fleet Manager
        JPanel fc = card(); fc.add(title("Fleet Manager")); fc.add(Box.createVerticalStrut(4));
        fleetInfoLabel = new JLabel(); fleetInfoLabel.setForeground(TEXT); fleetInfoLabel.setFont(new Font("SansSerif",Font.PLAIN,11));
        fleetInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT); fc.add(fleetInfoLabel); fc.add(Box.createVerticalStrut(6));

        fc.add(label("BUY VEHICLE"));
        buyCombo = new JComboBox<>();
        if (fleetManager!=null) for (VehicleModels m : fleetManager.listVehicleModels())
            buyCombo.addItem(m.getSpecs().model()+" ("+m.getSpecs().type()+") $"+m.getSpecs().price());
        buyCombo.setMaximumSize(new Dimension(220,24)); buyCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        fc.add(buyCombo); fc.add(Box.createVerticalStrut(3));
        JButton buyBtn=accentBtn("Buy Vehicle"); buyBtn.addActionListener(e->doBuy()); fc.add(buyBtn); fc.add(Box.createVerticalStrut(8));

        fc.add(label("YOUR VEHICLES"));
        vehicleCombo = new JComboBox<>(); vehicleCombo.setMaximumSize(new Dimension(220,24)); vehicleCombo.setAlignmentX(Component.LEFT_ALIGNMENT);
        vehicleCombo.addActionListener(e->updateVehicleDetail());
        fc.add(vehicleCombo); fc.add(Box.createVerticalStrut(3));

        // Vehicle detail panel
        vehicleDetailLabel = new JLabel("<html><i>Select a vehicle</i></html>");
        vehicleDetailLabel.setForeground(MUTED); vehicleDetailLabel.setFont(new Font("SansSerif",Font.PLAIN,10));
        vehicleDetailLabel.setAlignmentX(Component.LEFT_ALIGNMENT); fc.add(vehicleDetailLabel); fc.add(Box.createVerticalStrut(4));

        JButton sellBtn=btn("Sell Vehicle"); sellBtn.setBackground(RED); sellBtn.setForeground(TEXT);
        sellBtn.addActionListener(e->doSell()); fc.add(sellBtn); fc.add(Box.createVerticalStrut(2));
        JButton idleBtn=btn("Set Idle"); idleBtn.addActionListener(e->doSetIdle()); fc.add(idleBtn); fc.add(Box.createVerticalStrut(6));

        fc.add(label("ASSIGN ROUTE"));
        fc.add(smallText("Route tool → click stops → Assign")); fc.add(Box.createVerticalStrut(3));
        JButton assignBtn=btn("Assign Route"); assignBtn.addActionListener(e->doAssignRoute()); fc.add(assignBtn); fc.add(Box.createVerticalStrut(2));
        JButton clearBtn=btn("Clear Route Pts"); clearBtn.addActionListener(e->{pendingRoute.clear();status("Cleared.");}); fc.add(clearBtn);

        // Tile Inspector
        JPanel tc = card(); tc.add(title("Tile Inspector")); tc.add(Box.createVerticalStrut(3));
        tileInfoLabel = new JLabel("<html><i>Click tile in Inspect mode</i></html>");
        tileInfoLabel.setForeground(TEXT); tileInfoLabel.setFont(new Font("SansSerif",Font.PLAIN,10));
        tileInfoLabel.setAlignmentX(Component.LEFT_ALIGNMENT); tc.add(tileInfoLabel);

        // Legend
        JPanel lg = card(); lg.add(title("Legend")); lg.add(Box.createVerticalStrut(3));
        lg.add(lRow(new Color(78,82,88),"Road"));lg.add(lRow(new Color(64,110,200),"City"));
        lg.add(lRow(new Color(190,65,55),"Industry"));lg.add(lRow(new Color(55,145,75),"Forest"));
        lg.add(lRow(new Color(244,205,73),"Car"));lg.add(lRow(new Color(50,170,220),"Bus"));
        lg.add(lRow(new Color(200,80,60),"Truck"));lg.add(lRow(new Color(40,130,220),"Bus stop"));
        lg.add(lRow(new Color(220,150,30),"Freight stop"));lg.add(lRow(new Color(180,100,210),"Garage"));

        // Minimap
        JPanel mm = card(); mm.add(title("Minimap")); mm.add(Box.createVerticalStrut(3));
        mm.add(smallText("Click to navigate")); mm.add(Box.createVerticalStrut(2));
        JPanel minimap = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int w=map.getWidth(),h=map.getHeight(); float sx=(float)getWidth()/w,sy=(float)getHeight()/h;
                for (int y=0;y<h;y++) for (int x=0;x<w;x++) {
                    TileType t=map.getTile(x,y).getType();
                    g.setColor(switch(t){case ROAD->new Color(78,82,88);case CITY->new Color(64,110,200);case INDUSTRY->new Color(190,65,55);case FOREST->new Color(55,145,75);default->new Color(210,190,145);});
                    g.fillRect((int)(x*sx),(int)(y*sy),Math.max(1,(int)sx+1),Math.max(1,(int)sy+1));
                }
                if (fleetManager!=null) { g.setColor(new Color(244,205,73)); for (Vehicle v:fleetManager.getAllVehicles()) { var p=v.getCurrentPosition(); if(p!=null)g.fillRect((int)(p.x()*sx)-1,(int)(p.y()*sy)-1,3,3); }}
                // Viewport rectangle
                JViewport vp = mapScroll.getViewport();
                Point pos = vp.getViewPosition(); Dimension vs = vp.getExtentSize();
                int tileSize = 20;
                g.setColor(new Color(255,255,255,140));
                ((Graphics2D)g).setStroke(new BasicStroke(1.5f));
                g.drawRect((int)(pos.x*sx/tileSize),(int)(pos.y*sy/tileSize),(int)(vs.width*sx/tileSize),(int)(vs.height*sy/tileSize));
            }
        };
        minimap.setPreferredSize(new Dimension(200,200)); minimap.setMaximumSize(new Dimension(200,200));
        minimap.setBackground(BG); minimap.setAlignmentX(Component.LEFT_ALIGNMENT);
        minimap.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                float sx=(float)minimap.getWidth()/map.getWidth(), sy=(float)minimap.getHeight()/map.getHeight();
                int tileX=(int)(e.getX()/sx), tileY=(int)(e.getY()/sy);
                int tileSize=20;
                JViewport vp=mapScroll.getViewport(); Dimension vs=vp.getExtentSize();
                int scrollX=tileX*tileSize-vs.width/2, scrollY=tileY*tileSize-vs.height/2;
                scrollX=Math.max(0,Math.min(scrollX,mapPanel.getWidth()-vs.width));
                scrollY=Math.max(0,Math.min(scrollY,mapPanel.getHeight()-vs.height));
                vp.setViewPosition(new Point(scrollX,scrollY));
            }
        });
        new Timer(500,e->minimap.repaint()).start();
        mm.add(minimap);

        sb.add(fc);sb.add(Box.createVerticalStrut(6));sb.add(tc);sb.add(Box.createVerticalStrut(6));sb.add(lg);sb.add(Box.createVerticalStrut(6));sb.add(mm);

        JScrollPane sp = new JScrollPane(sb); sp.setPreferredSize(new Dimension(245,0));
        sp.setBorder(BorderFactory.createEmptyBorder()); sp.getViewport().setBackground(BG);
        sp.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER); sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private JPanel buildStatusBar() {
        JPanel bar=new JPanel(new BorderLayout()); bar.setBackground(PANEL); bar.setBorder(new EmptyBorder(5,14,5,14));
        statusLabel=new JLabel("Road mode"); statusLabel.setForeground(MUTED); statusLabel.setFont(new Font("SansSerif",Font.PLAIN,12));
        bar.add(statusLabel,BorderLayout.WEST); return bar;
    }

    // ── Click Handler ─────────────────────────────────────────────────────────
    private void onMapClick(int x, int y) {
        switch (currentMode) {
            case BUILD_ROAD -> {
                if (!economy.spendBalance(ROAD_COST)){status("Not enough funds.");return;}
                BuildResult r=engine.tryBuildRoad(x,y);
                if (r==BuildResult.SUCCESS) status("Road built -$"+ROAD_COST);
                else if (r==BuildResult.ERROR_FOREST_REQUIRES_EXTRA_PAYMENT) {
                    int extra=engine.getForestRoadExtraCost();
                    if (JOptionPane.showConfirmDialog(this,"Forest clearing: extra $"+extra+". Proceed?","Forest",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION)
                        {BuildResult r2=engine.respondToForestRoadPayment(true);status(r2==BuildResult.SUCCESS?"Forest road built!":"Failed: "+r2);}
                    else {engine.respondToForestRoadPayment(false);economy.addBalance(ROAD_COST);status("Cancelled.");}
                } else {economy.addBalance(ROAD_COST);status("Cannot build: "+r);}
            }
            case PLACE_BUS_STOP -> {boolean ok=stopManager!=null&&stopManager.addStop(x,y,CargoType.PASSNGR);status(ok?"Bus stop placed.":"Cannot place here.");}
            case PLACE_FREIGHT_STOP -> {boolean ok=stopManager!=null&&stopManager.addStop(x,y,CargoType.FREIGHT);status(ok?"Freight stop placed.":"Cannot place here.");}
            case ADD_ROUTE_POINT -> {Stop s=findStop(x,y);if(s==null){status("No stop here.");return;}pendingRoute.add(s);status("Route pt "+pendingRoute.size());}
            case PLACE_TRAFFIC_LIGHT -> {
                String in=JOptionPane.showInputDialog(this,"Phase duration (ticks, e.g. 5-20):","Traffic Light",JOptionPane.PLAIN_MESSAGE);
                if(in==null)return; int ph; try{ph=Integer.parseInt(in.trim());}catch(Exception ex){status("Invalid.");return;}
                TrafficLightBuildResult r=trafficLightManager.purchaseAndPlaceTrafficLight(x,y,ph);
                status(r==TrafficLightBuildResult.SUCCESS?"Traffic light placed.":"Failed: "+r);
            }
            case PLACE_GARAGE -> {
                if(!economy.spendBalance(GARAGE_COST)){status("Not enough funds.");return;}
                try{GarageClass g=new GarageClass(x,y,Direction.SOUTH,map,economy);if(fleetManager!=null&&fleetManager.registerGarage(g))status("Garage built -$"+GARAGE_COST);
                else{economy.addBalance(GARAGE_COST);status("Cannot place garage.");}}
                catch(Exception e){economy.addBalance(GARAGE_COST);status("Error: "+e.getMessage());}
            }
            case INSPECT -> {
                TileType t=map.getTile(x,y).getType();
                StringBuilder i=new StringBuilder("<html><b>("+x+","+y+")</b> "+t+"<br>");
                if(t==TileType.INDUSTRY){Industry ind=map.getIndustryAt(x,y);if(ind!=null){i.append("<b>").append(ind.getType()).append("</b> (").append(ind.getKind()).append(")<br>");
                for(FreightType ft:ind.getInputs())i.append("In: ").append(ft).append(" ").append(ind.getStoredAmount(ft)).append("/").append(ind.getStoredAmount(ft)+ind.getEmptySpace(ft)).append("<br>");
                for(FreightType ft:ind.getOutputs())i.append("Out: ").append(ft).append(" ").append(ind.getStoredAmount(ft)).append("/").append(ind.getStoredAmount(ft)+ind.getEmptySpace(ft)).append("<br>");}}
                else if(t==TileType.CITY){City c=map.getCityAt(x,y);if(c!=null)i.append("<b>City: ").append(c.getName()).append("</b><br>Accepts freight<br>");}
                else if(t==TileType.ROAD){Stop s=findStop(x,y);if(s!=null)i.append("Stop: ").append(s instanceof BusStop?"Bus":"Freight").append("<br>");if(trafficLightManager.hasTrafficLight(x,y))i.append("Traffic light<br>");}
                i.append("</html>"); tileInfoLabel.setText(i.toString()); status("Inspecting ("+x+","+y+")");
            }
        }
        refresh();
    }

    private Stop findStop(int x,int y){if(stopManager==null)return null;StopManager.Coord c=new StopManager.Coord(x,y);Stop s=stopManager.getBusStops().get(c);return s!=null?s:stopManager.getFreightStops().get(c);}

    // ── Actions ───────────────────────────────────────────────────────────────
    private void doBuy(){
        int idx=buyCombo.getSelectedIndex();if(idx<0||fleetManager==null)return;
        VehicleModels m=fleetManager.listVehicleModels().get(idx);
        boolean ok=fleetManager.buyVehicle(m);
        status(ok?"Bought "+m.getSpecs().model()+" -$"+m.getSpecs().price():"Cannot buy.");refresh();
    }
    private void doSell(){Vehicle v=getSel();if(v==null)return;int p=fleetManager.sellVehicle(v.getId());status(p>0?"Sold +$"+p:"Cannot sell.");refresh();}
    private void doSetIdle(){Vehicle v=getSel();if(v==null)return;fleetManager.setVehicleIdle(v.getId(),false);status("Set idle.");}
    private void doAssignRoute(){
        Vehicle v=getSel();if(v==null){status("Select vehicle.");return;}if(pendingRoute.size()<2){status("Need 2+ stops.");return;}
        Stop f=pendingRoute.get(0);boolean ok;
        if(f instanceof BusStop){List<BusStop>bs=new ArrayList<>();for(Stop s:pendingRoute){if(!(s instanceof BusStop)){status("Mixed types.");return;}bs.add((BusStop)s);}ok=fleetManager.assignPassngrRoute(v.getId(),bs,true);}
        else if(f instanceof FreightStop){List<FreightStop>fs=new ArrayList<>();for(Stop s:pendingRoute){if(!(s instanceof FreightStop)){status("Mixed types.");return;}fs.add((FreightStop)s);}ok=fleetManager.assignFreightRoute(v.getId(),fs,true);}
        else{status("Unknown stop.");return;}
        if(ok){status("Route assigned!");pendingRoute.clear();}else status("Route failed.");refresh();
    }
    private Vehicle getSel(){if(fleetManager==null)return null;int i=vehicleCombo.getSelectedIndex();List<Vehicle>vs=fleetManager.getAllVehicles();return(i>=0&&i<vs.size())?vs.get(i):null;}
    private void doSave(){if(econManager==null)return;try{SaveService.save(Path.of("savegame.json"),engine,map,econManager,trafficLightManager);status("Saved!");}catch(Exception e){status("Save failed.");}}
    private void doLoad(){if(econManager==null)return;try{SaveService.load(Path.of("savegame.json"),engine,map,econManager,trafficLightManager);status("Loaded!");refresh();}catch(Exception e){status("Load failed.");}}

    private void updateVehicleDetail(){
        Vehicle v=getSel();
        if(v==null){vehicleDetailLabel.setText("<html><i>Select a vehicle</i></html>");return;}
        int amt=((BaseVehicle)v).getCarryingAmount();
        String cargo=amt>0?((BaseVehicle)v).getCarryingType()+": "+amt:"Empty";
        vehicleDetailLabel.setText("<html><b>"+v.getModel()+"</b> #"+v.getId()+"<br>"+
            "Type: "+v.getType()+" | Cap: "+v.getCapacity()+"<br>"+
            "State: "+v.getState()+" | Age: "+v.getAge()+" ticks<br>"+
            "Cost: $"+v.getInitPrice()+" | Cargo: "+cargo+"</html>");
    }

    private void setMode(MapPanel.ClickMode mode){
        currentMode=mode;mapPanel.setClickMode(mode);
        JButton[]all={roadBtn,busStopBtn,freightBtn,routeBtn,inspectBtn,tlBtn,garageBtn};
        for(JButton b:all){b.setBackground(new Color(67,76,89));b.setForeground(TEXT);}
        JButton a=switch(mode){case BUILD_ROAD->roadBtn;case PLACE_BUS_STOP->busStopBtn;case PLACE_FREIGHT_STOP->freightBtn;case ADD_ROUTE_POINT->routeBtn;case INSPECT->inspectBtn;case PLACE_TRAFFIC_LIGHT->tlBtn;case PLACE_GARAGE->garageBtn;};
        a.setBackground(GREEN);a.setForeground(new Color(20,20,20));
        status(switch(mode){case BUILD_ROAD->"Road mode — $"+ROAD_COST+" each";case PLACE_BUS_STOP->"Bus Stop — click road";case PLACE_FREIGHT_STOP->"Freight — click road near industry";case ADD_ROUTE_POINT->"Route — click stops";case INSPECT->"Inspect — click tile";case PLACE_TRAFFIC_LIGHT->"Traffic Light — click crossroad $"+TL_COST;case PLACE_GARAGE->"Garage — click road $"+GARAGE_COST;});
    }

    private void refresh(){
        fundsLabel.setText("$"+String.format("%,d",economy.getBalance()));
        tickLabel.setText("Tick: "+engine.getTickCount());
        int vc=fleetManager!=null?fleetManager.getAllVehicles().size():0;
        int gc=fleetManager!=null?fleetManager.getAllGarages().size():0;
        int bs=stopManager!=null?stopManager.getBusStops().size():0;
        int fs=stopManager!=null?stopManager.getFreightStops().size():0;
        fleetInfoLabel.setText("<html>Vehicles: <b>"+vc+"</b> Garages: <b>"+gc+"</b><br>Bus: <b>"+bs+"</b> Freight: <b>"+fs+"</b> Route: <b>"+pendingRoute.size()+"</b></html>");
        if(vc!=lastVehicleCount){lastVehicleCount=vc;int sel=vehicleCombo.getSelectedIndex();vehicleCombo.removeAllItems();
        if(fleetManager!=null)for(Vehicle v:fleetManager.getAllVehicles()){int a=((BaseVehicle)v).getCarryingAmount();
        vehicleCombo.addItem("#"+v.getId()+" "+v.getModel()+" ("+v.getState()+")"+(a>0?" "+((BaseVehicle)v).getCarryingType()+":"+a:""));}
        if(sel>=0&&sel<vehicleCombo.getItemCount())vehicleCombo.setSelectedIndex(sel);}
    }
    private void status(String m){statusLabel.setText(m);}

    // ── Helpers ───────────────────────────────────────────────────────────────
    private JPanel card(){JPanel c=new JPanel();c.setBackground(CARD);c.setBorder(new EmptyBorder(10,12,10,12));c.setLayout(new BoxLayout(c,BoxLayout.Y_AXIS));c.setAlignmentX(Component.LEFT_ALIGNMENT);return c;}
    private JLabel title(String t){JLabel l=new JLabel(t);l.setForeground(ACCENT);l.setFont(new Font("SansSerif",Font.BOLD,13));l.setAlignmentX(Component.LEFT_ALIGNMENT);return l;}
    private JLabel label(String t){JLabel l=new JLabel(t);l.setForeground(MUTED);l.setFont(new Font("SansSerif",Font.BOLD,9));l.setAlignmentX(Component.LEFT_ALIGNMENT);return l;}
    private JLabel smallText(String t){JLabel l=new JLabel(t);l.setForeground(MUTED);l.setFont(new Font("SansSerif",Font.PLAIN,9));l.setAlignmentX(Component.LEFT_ALIGNMENT);return l;}
    private JPanel lRow(Color c,String t){JPanel r=new JPanel(new FlowLayout(FlowLayout.LEFT,4,1));r.setOpaque(false);r.setAlignmentX(Component.LEFT_ALIGNMENT);JLabel s=new JLabel();s.setOpaque(true);s.setBackground(c);s.setPreferredSize(new Dimension(10,10));JLabel l=new JLabel(t);l.setForeground(TEXT);l.setFont(new Font("SansSerif",Font.PLAIN,10));r.add(s);r.add(l);return r;}
    private JLabel tLabel(String t){JLabel l=new JLabel(t);l.setForeground(MUTED);l.setFont(new Font("SansSerif",Font.BOLD,8));l.setAlignmentX(Component.CENTER_ALIGNMENT);return l;}
    private JButton btn(String t){JButton b=new JButton(t);b.setFocusPainted(false);b.setOpaque(true);b.setContentAreaFilled(true);b.setBorderPainted(false);b.setBackground(new Color(67,76,89));b.setForeground(TEXT);b.setFont(new Font("SansSerif",Font.BOLD,10));b.setBorder(new EmptyBorder(6,10,6,10));b.setMaximumSize(new Dimension(215,24));b.setAlignmentX(Component.LEFT_ALIGNMENT);b.setCursor(new Cursor(Cursor.HAND_CURSOR));return b;}
    private JButton accentBtn(String t){JButton b=btn(t);b.setBackground(ACCENT);b.setForeground(new Color(35,28,18));return b;}
    private JButton sBtn(String t){JButton b=new JButton(t);b.setFocusPainted(false);b.setOpaque(true);b.setContentAreaFilled(true);b.setBorderPainted(false);b.setBackground(new Color(67,76,89));b.setForeground(TEXT);b.setFont(new Font("SansSerif",Font.BOLD,11));b.setBorder(new EmptyBorder(4,7,4,7));b.setCursor(new Cursor(Cursor.HAND_CURSOR));return b;}
    private JButton tBtn(String t){JButton b=new JButton(t);b.setFocusPainted(false);b.setOpaque(true);b.setContentAreaFilled(true);b.setBorderPainted(false);b.setBackground(new Color(67,76,89));b.setForeground(TEXT);b.setFont(new Font("SansSerif",Font.BOLD,9));b.setBorder(new EmptyBorder(8,3,8,3));b.setMaximumSize(new Dimension(70,30));b.setAlignmentX(Component.CENTER_ALIGNMENT);b.setCursor(new Cursor(Cursor.HAND_CURSOR));return b;}
    public void showWindow(){setVisible(true);}
}
