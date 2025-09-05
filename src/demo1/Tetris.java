package demo1;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;

public class Tetris extends JPanel {
    //声明正在下落的四方格
    private Tetromino currentOne = Tetromino.randomOne();

    //声明即将下落的四方格
    private Tetromino nextOne = Tetromino.randomOne();

    //声明游戏区域
    private Cell[][] wall = new Cell[18][9];

    //声明单元格大小
    public static final int CELL_SIZE = 48;

    //声明游戏分数池
    int[] sores_pool = {0, 1 , 2, 5, 10};

    //声明游戏得分
    int totalScores = 0;

    //声明消除行数
    int totalLines = 0;

    //声明游戏状态：游戏中、暂停、游戏结束
    public static final int PLAYING = 0;
    public static final int PAUSE = 1;
    public static final int GAMEOVER = 2;

    //声明游戏状态
    private int game_state = PLAYING;

    //声明游戏状态显示
    String[] show_state = {"P[暂停]","C[继续]","S[重来]"};

    //声明图片文件
    public static BufferedImage I;
    public static BufferedImage J;
    public static BufferedImage L;
    public static BufferedImage O;
    public static BufferedImage S;
    public static BufferedImage T;
    public static BufferedImage Z;
    public static BufferedImage background;

    //载入图片
    static{
        try {
            I = ImageIO.read(new File(Thread.currentThread().getContextClassLoader().getResource("image/I.png").getPath()));
            J = ImageIO.read(new File(Thread.currentThread().getContextClassLoader().getResource("image/J.png").getPath()));
            L = ImageIO.read(new File(Thread.currentThread().getContextClassLoader().getResource("image/L.png").getPath()));
            O = ImageIO.read(new File(Thread.currentThread().getContextClassLoader().getResource("image/O.png").getPath()));
            S = ImageIO.read(new File(Thread.currentThread().getContextClassLoader().getResource("image/S.png").getPath()));
            T = ImageIO.read(new File(Thread.currentThread().getContextClassLoader().getResource("image/T.png").getPath()));
            Z = ImageIO.read(new File(Thread.currentThread().getContextClassLoader().getResource("image/Z.png").getPath()));
            background = ImageIO.read(new File(Thread.currentThread().getContextClassLoader().getResource("image/background.png").getPath()));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void paint(Graphics g) {
        g.drawImage(background, 0, 0, null);

        //平移坐标轴
        g.translate(56,39);

        //绘制游戏区域
        paintWall(g);

        //绘制正在下落的四方格
        paintCurrentOne(g);

        //绘制即将下落的四方格
        paintNextOne(g);

        //绘制得分
        paintSores(g);

        //绘制游戏状态
        paintState(g);
    }

    public void start(){
        game_state = PLAYING;
        KeyListener kl = new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                switch (code){
                    case KeyEvent.VK_DOWN -> {sortDropAction();repaint();}//下落一格
                    case KeyEvent.VK_LEFT -> {moveLeftAction();repaint();}//左移一格
                    case KeyEvent.VK_RIGHT -> {moveRightAction();repaint();}//右移一格
                    case KeyEvent.VK_UP -> {rotateAction();repaint();}//顺时针旋转
                    case KeyEvent.VK_SPACE -> {handDropAction();repaint();}//瞬间下落
                    case KeyEvent.VK_P -> {
                        if (game_state == PLAYING){
                            game_state = PAUSE;
                        }
                        repaint();
                    }//暂停
                    case KeyEvent.VK_C -> {
                        if (game_state == PAUSE){
                            game_state = PLAYING;
                        }
                    }//继续
                    case KeyEvent.VK_S -> {
                        game_state = PLAYING;
                        wall = new Cell[18][9];
                        totalScores = 0;
                        totalLines = 0;
                        currentOne = Tetromino.randomOne();
                        nextOne = Tetromino.randomOne();
                    }//重来
                }
            }
        };
        //注册监听器
        this.addKeyListener(kl);
        //设置焦点
        this.requestFocus();

        //判断游戏状态
        while (true){
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }

            if(game_state == PLAYING){
                //能否下落
                if(canDrop()){
                    currentOne.softDrop();
                }else{
                    //嵌入wall
                    landToWall();
                    //消行
                    destroyLine();
                    //判断游戏是否结束
                    if(isGameOver()){
                        game_state = GAMEOVER;
                    }else {
                        //生成新的四方格
                        currentOne = nextOne;
                        nextOne = Tetromino.randomOne();
                    }
                }
                //重绘
                repaint();
            }
        }
    }

    //创建顺时针旋转
    public void rotateAction(){
        currentOne.rotateRight();
        //判断是否越界或重合
        if (outOfBounds() || coincide()){
            currentOne.rotateLeft();
        }
    }

    //瞬间下落
    public void handDropAction(){
        while (canDrop()) {
            currentOne.softDrop();
        }
        //嵌入wall
        landToWall();
        //消行
        destroyLine();
        //判断游戏是否结束
        if(isGameOver()){
            game_state = GAMEOVER;
        }else {
            //生成新的四方格
            currentOne = nextOne;
            nextOne = Tetromino.randomOne();
        }
    }

    //四方格下落一格or嵌入wall
    public void sortDropAction(){
        if(canDrop()){
            //下落一格
            currentOne.softDrop();
        }else {
            //嵌入wall
            landToWall();
            //消行
            destroyLine();
            //判断游戏是否结束
            if(isGameOver()){
                game_state = GAMEOVER;
            }else {
                //生成新的四方格
                currentOne = nextOne;
                nextOne = Tetromino.randomOne();
            }
        }
    }

    //嵌入墙体
    public void landToWall(){
        Cell[] cells = currentOne.cells;
        for (Cell cell : cells) {
            int row = cell.getRow();
            int col = cell.getCol();
            wall[row][col] = cell;
        }
    }

    //判断四方格能否下落一格
    public boolean canDrop(){
        Cell[] cells = currentOne.cells;
        for (Cell cell : cells) {
            int row = cell.getRow();
            int col = cell.getCol();
            //判断是否到达底部
            if(row == wall.length - 1) {
                return false;
            }else if(wall[row + 1][col] != null){
                return false;
            }
        }
        return true;
    }

    //消行方法
    public void destroyLine(){
        int lines = 0;
        int[] rows = new int[4];
        Cell[] cells = currentOne.cells;
        for (int i = 0; i < 4; i++) {
            rows[i] = cells[i].getRow();
        }
        //排顺序使其从小到大检查，不会漏消行
        Arrays.sort(rows);
        for (int row : rows){
            //判断当前行是否已满
            if(isFullLine(row)){
                lines++;
                //从当前行开始，将所有行复制下移
                for (int i = row; i > 0; i--) {
                    System.arraycopy(wall[i - 1], 0, wall[i], 0, wall[0].length);
                }
                //将第一行置空
                wall[0] = new Cell[9];
            }
        }
        //根据消除行数与计算得分
        totalLines += lines;
        totalScores += sores_pool[lines];
    }

    //判断当前行是否已满
    public boolean isFullLine(int row){
        Cell[] cells = wall[row];
        for (Cell cell : cells) {
            if(cell == null){
                return false;
            }
        }
        return true;
    }

    //判断游戏是否结束
    public boolean isGameOver(){
        Cell[] cells = nextOne.cells;
        for (Cell cell : cells) {
            int row = cell.getRow();
            int col = cell.getCol();
            if (wall[row][col] != null){
                return true;
            }
        }
        return false;
    }

    //绘制游戏状态
    public void paintState(Graphics g){
        if(game_state == PLAYING){
            g.drawString(show_state[PLAYING], 520, 733);
        }else if(game_state == PAUSE){
            g.drawString(show_state[PAUSE], 520, 733);
        }else if(game_state == GAMEOVER){
            g.drawString(show_state[GAMEOVER], 520, 733);
            g.setColor(Color.RED);
            g.setFont(new Font("宋体", Font.BOLD, 60));
            g.drawString("游戏结束！", 70, 410);
        }
    }

    //绘制得分及消除行数
    public void paintSores(Graphics g){
        g.setFont(new Font("宋体", Font.BOLD, 40));
        g.drawString("得分：" + totalScores, 520, 297);
        g.drawString("行数：" + totalLines, 520, 515);
    }

    //绘制正在下落的四方格
    public void paintCurrentOne(Graphics g){
        Cell[] cells = currentOne.cells;
        for (Cell cell : cells) {
            int x = cell.getCol() * CELL_SIZE;
            int y = cell.getRow() * CELL_SIZE;
            g.drawImage(cell.getImage(), x, y, null);
        }
    }

    //绘制即将下落的四方格
    public void paintNextOne(Graphics g){
        Cell[] cells = nextOne.cells;
        for (Cell cell : cells) {
            int x = cell.getCol() * CELL_SIZE + 380;
            int y = cell.getRow() * CELL_SIZE + 30;
            g.drawImage(cell.getImage(), x, y, null);
        }
    }

    //绘制游戏区域
    public void paintWall(Graphics g){
        for (int i = 0; i < wall.length; i++) {
            for (int j = 0; j < wall[i].length; j++) {
                int x = j * CELL_SIZE;
                int y = i * CELL_SIZE;
                Cell cell = wall[i][j];
                if (cell != null){
                    //填充方块
                    g.drawImage(cell.getImage(), x, y, null);
                }else{
                    //画正方形方框
                    g.drawRect(x, y, CELL_SIZE, CELL_SIZE);
                }
            }
        }
    }

    //判断方块是否出界
    public boolean outOfBounds(){
        Cell[] cells = currentOne.cells;
        for (Cell cell : cells) {
            int col = cell.getCol();
            int row = cell.getRow();
            if (row < 0 || row > wall.length - 1 || col < 0 || col > wall[0].length - 1) {
                return true;
            }
        }
        return false;
    }

    //判断方块是否与游戏区域中的方块重叠
    public boolean coincide(){
        Cell[] cells = currentOne.cells;
        for (Cell cell : cells) {
            int col = cell.getCol();
            int row = cell.getRow();
            if (wall[row][col] != null) {
                return true;
            }
        }
        return false;
    }

    //四方格左移
    public void moveLeftAction(){
        currentOne.moveLeft();
        //判断越界或重合
        if (outOfBounds() || coincide()){
            currentOne.moveRight();
        }
    }

    //四方格右移
    public void moveRightAction(){
        currentOne.moveRight();
        //判断越界或重合
        if (outOfBounds() || coincide()){
            currentOne.moveLeft();
        }
    }



    public static void main(String[] args) {
        //创建窗口
        JFrame frame = new JFrame("俄罗斯方块");

        //创建游戏界面（面板）
        Tetris panel = new Tetris();

        //将游戏界面添加到窗口中
        frame.add(panel);

        //设置窗口可见
        frame.setVisible(true);

        //设置窗口大小
        frame.setSize(810, 940);

        //设置窗口居中
        frame.setLocationRelativeTo(null);

        //设置窗口关闭时退出程序
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        //开始游戏
        panel.start();
    }
}
