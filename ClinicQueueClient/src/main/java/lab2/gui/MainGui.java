package lab2.gui;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import lab2.api.ApiClient;
import lab2.api.HttpApiClient;
import lab2.exception.ApiClientException;
import lab2.exception.SerialException;
import lab2.exception.TicketServiceException;
import lab2.heap.BinHeap;
import lab2.io.serializable.SchemaVersions;
import lab2.io.serializable.binary.BinSerializable;
import lab2.io.serializable.json.JsonSerializer;
import lab2.io.serializable.Serializer;
import lab2.tickets.*;
import javafx.scene.control.ScrollPane;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.concurrent.ExecutionException;


import static lab2.io.serializable.SchemaVersions.CURRENT_VERSION;
import static lab2.io.serializable.SchemaVersions.MIN_SUPPORTED_VERSION;

public class MainGui extends Application {
    private static final int MAX_TABLE_ITEMS = 1000;
    private int countUrgent = 0;
    private boolean heapWriteLocked = false;
    private int activeSaves = 0;
    private final Comparator<Ticket> comparator= (ticket1, ticket2) -> {
        int res = Integer.compare(ticket1.getPriority(), ticket2.getPriority());
        if (res == 0) {
            res = ticket1.getTime().compareTo(ticket2.getTime());
        }
        return res;
    };
    private BinHeap<Ticket> heap;
    private ApiClient client;
    private static class TicketForm {
        final Dialog<ButtonType> dialog = new Dialog<>();
        final ComboBox<TicketType> comboType = new ComboBox<>();
        final TextField cardNum = new TextField();
        final TextField name = new TextField();
        final TextField office = new TextField();
        final ComboBox<Integer> priority = new ComboBox<>();
        final TextField time = new TextField();
        final TextField address = new TextField();
        final TextField comment = new TextField();
        final ComboBox<Boolean> confirmed = new ComboBox<>();
    }

    @Override
    public void start(Stage stage) {
        client = new HttpApiClient();
        BorderPane borderPane = new BorderPane();
        TableView<Ticket> table = new TableView<>();
        TicketTableConfig.config(table);
        ObservableList<Ticket> array = FXCollections.observableArrayList();
        table.setItems(array);
        HeapVisualizer canvas = new HeapVisualizer();
        canvas.setWidth(600);
        canvas.setHeight(900);
        ScrollPane scrollPane = new ScrollPane(canvas);
        SplitPane splitPane = new SplitPane(table, scrollPane);
        splitPane.setDividerPositions(0.45);
        borderPane.setCenter(splitPane);
        table.setMinWidth(0);
        scrollPane.setMinWidth(0);
        HBox hBox = new HBox(40);
        HBox hBox1 = new HBox(40);
        HBox hBox2 = new HBox(30);
        HBox hBox3 = new HBox(40);
        VBox vBox = new VBox(20);
        Button add = new Button("add");
        Button editable = new Button("Edit");
        Button delete = new Button("Delete");
        Button load = new Button("Load");
        Button save = new Button("Save");
        Button refresh = new Button("Refresh");
        Button nextTicket = new Button("Next Ticket");
        Button search = new Button("Search");
        Label label = new Label("Card Number:");
        TextField searchText = new TextField();
        Label percentProgress = new Label("");
        searchText.setPromptText("Card number:");
        Button cancel = new Button("Cancel");
        Button getU = new Button("Get");
        Label mostLb = new Label("Most Urgent:");
        Button changeP = new Button("Change Priority");
        Button merge = new Button("Merge");
        TextField mostK = new TextField();
        mostK.setPromptText("Input count: ");
        ProgressBar progressBar = new ProgressBar();
        editable.setDisable(true);
        delete.setDisable(true);
        cancel.setDisable(true);
        changeP.setDisable(true);
        listenerTableProperty(table, delete, editable, changeP);
        hBox.getChildren().addAll(load,save,add, editable, nextTicket, delete);
        hBox1.getChildren().addAll(label, searchText, search);
        hBox2.getChildren().addAll(cancel, progressBar, percentProgress,refresh);
        hBox3.getChildren().addAll(mostLb, mostK, getU, changeP, merge);
        vBox.getChildren().addAll(hBox, hBox1, hBox2, hBox3);
        borderPane.setBottom(vBox);
        hBox.setAlignment(Pos.CENTER);
        hBox1.setAlignment(Pos.CENTER);
        hBox2.setAlignment(Pos.CENTER);
        hBox3.setAlignment(Pos.CENTER);
        vBox.setAlignment(Pos.CENTER);
        vBox.setPadding(new Insets(10));
        merge.setOnAction(e -> {
            handleMerge(merge, load,add, editable, delete, nextTicket, changeP, cancel, table, stage, progressBar, percentProgress, array, canvas);
        });
        changeP.setOnAction(e -> {
            handleChangeP(table, array, canvas);
        });
        getU.setOnAction(event -> {
            handleUrgent(mostK,array,canvas);
        });
        search.setOnAction((event -> {
            handleSearch(searchText, canvas);
        }));
        refresh.setOnAction((e)->{
            refreshView(array,canvas);
        });
        delete.setOnAction((event -> {
            handleDelete(table, array, canvas);
        }));
        nextTicket.setOnAction(e -> handleNext(array, canvas));
        add.setOnAction(event -> {
            handleAdd(array, canvas);
        });
        save.setOnAction(event -> {
            handleSave(stage,editable,changeP,table);
        });
        load.setOnAction(event -> {
            handleLoad(stage,array,canvas,progressBar,percentProgress,cancel,load,merge,add,editable,delete,nextTicket,changeP,table);
        });
        editable.setOnAction(event -> {
            handleEdit(table, array, canvas);
        });
        refreshView(array,canvas);
        Scene scene = new Scene(borderPane, 1200, 800);
        stage.setTitle("Patients Tickets");
        stage.setScene(scene);
        stage.show();
    }

    private void handleSearch(TextField searchText, HeapVisualizer canvas) {
        String text = searchText.getText().trim();
        int num;
        try {
        num = Integer.parseInt(text);
        Task<Ticket> task = new Task<>() {
            @Override
            protected Ticket call() throws Exception {
                return client.findById(num);
            }
        };
        Thread thread = new Thread(task);
        task.setOnSucceeded(ev -> {
            Ticket ticket = task.getValue();
            Alert alert = infoAlertTicket("Search result", null, ticket, "Search Ticket: ");
            alert.showAndWait();
        });
        task.setOnFailed((ev)->{
            Throwable e = task.getException();
            errAlert(e.getClass().toString(), null, e.getMessage()).showAndWait();
        });
        thread.setDaemon(true);
        thread.start();
        }catch (NumberFormatException e){
            errAlert("Incorect number",null,e.getMessage()).showAndWait();
        }
    }
    private void handleChangeP(TableView<Ticket> table, ObservableList<Ticket> array, HeapVisualizer canvas) {
        Ticket ticket = table.getSelectionModel().getSelectedItem();
        if (ticket != null) {
            Dialog<ButtonType> dialog = new Dialog<>();
            ComboBox<Integer> prior = new ComboBox<>();
            prior.getItems().addAll(0, 1, 2, 3);
            prior.getSelectionModel().selectFirst();
            dialog.getDialogPane().setContent(prior);
            dialog.setTitle("Change Priority");
            dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
            dialog.setWidth(400);
            dialog.setHeight(300);
            dialog.getDialogPane().setPadding(new Insets(50));
            Optional<ButtonType> showRes = dialog.showAndWait();
            if (showRes.isPresent() && showRes.get() == ButtonType.OK) {
                try {
                    Task<Void> task = new Task<>() {
                        @Override
                        protected Void call() throws Exception {
                            client.changeP(prior.getValue(),ticket.getCardNumber());
                            return null;
                        }
                    };
                    Thread thread = new Thread(task);
                    task.setOnSucceeded(ev -> {
                        refreshView(array, canvas);
                    });
                    task.setOnFailed((ev)->{
                        Throwable e = task.getException();
                        errAlert("Incorrect argument", null, e.getMessage()).showAndWait();
                    });
                    thread.setDaemon(true);
                    thread.start();
                }catch (TicketServiceException e){
                    errAlert("Ticket Exception", null, e.getMessage()).showAndWait();
                }

            }
        } else {
            errAlert("Item is null", null, "Selected item is null").showAndWait();
        }
    }

    private void handleDelete(TableView<Ticket> table, ObservableList<Ticket> array, HeapVisualizer canvas) {
        Ticket selected = table.getSelectionModel().getSelectedItem();
        try {
            if (selected == null) {
                throw new IllegalArgumentException("Field is null");
            }
            Task<Void> task = new Task<>() {
                @Override
                protected Void call() throws Exception {
                    client.delete(selected.getCardNumber());
                    return null;
                }
            };
            Thread thread = new Thread(task);
            task.setOnSucceeded(ev -> {
                refreshView(array, canvas);
                infoAlertTicket("Delete Ticket", "Ticket was deleted", selected, "Deleted element: ").showAndWait();
            });
            task.setOnFailed((ev)->{
                Throwable e = task.getException();
                errAlert("Incorrect argument", null, e.getMessage()).showAndWait();
            });
            thread.setDaemon(true);
            thread.start();

        } catch (TicketServiceException | IllegalArgumentException e) {
            Alert alert = errAlert("Incorrect argument", null, e.getMessage());
            alert.showAndWait();
        }
    }

    private void handleNext(ObservableList<Ticket> array, HeapVisualizer canvas) {
        Task<Ticket> task = new Task<>() {
            @Override
            protected Ticket call() throws Exception {
                return client.next();
            }
        };
        Thread thread = new Thread(task);
        task.setOnSucceeded(ev -> {
            Alert alert = infoAlertTicket("Next Ticket", "The most urgent ticket", task.getValue(), "Next Ticket: ");
            alert.showAndWait();
        });
        task.setOnFailed((ev)->{
            Throwable e = task.getException();
            errAlert("Error", null, e.getMessage()).showAndWait();
        });
        thread.setDaemon(true);
        thread.start();
    }

    private void handleAdd(ObservableList<Ticket> array, HeapVisualizer canvas) {
        TicketForm form = editdialog("add Field",false);
        Optional<ButtonType> showres = form.dialog.showAndWait();
        if (showres.isPresent() && showres.get() == ButtonType.OK) {
            try {
                Ticket res = applyTicketForm(form,false,0);
                Task<Void> task = new Task<>() {
                    @Override
                    protected Void call() throws Exception {
                        client.add(res);
                        return null;
                    }
                };
                Thread thread = new Thread(task);
                task.setOnSucceeded(ev -> {
                    refreshView(array, canvas);
                });
                task.setOnFailed((ev)->{
                    Throwable e = task.getException();
                    errAlert("Incorrect argument", null, e.getMessage()).showAndWait();
                });
                thread.setDaemon(true);
                thread.start();
            } catch (TicketServiceException | IllegalArgumentException | DateTimeParseException e) {
               errAlert("Incorrect argument", null, e.getMessage()).showAndWait();
            }
        }
    }

    private void handleUrgent(TextField mostK,ObservableList<Ticket> array, HeapVisualizer canvas) {
        try {
            int num = Integer.parseInt(mostK.getText().trim());
            Task<Ticket[]> task = new Task<>() {
                @Override
                protected Ticket[] call() throws Exception {
                    return client.mostUrgent(num);
                }
            };
            Thread thread = new Thread(task);
            task.setOnSucceeded(ev -> {
                refreshView(array, canvas);
                Ticket[] tickets = task.getValue();
                countUrgent = 0;
                Dialog<Void> dialog = new Dialog<>();
                dialog.setTitle("Most urgent tickets");
                dialog.setHeaderText("Ticket information");
                Label ticketInfo = new Label();
                Button back = new Button("Back");
                Button next = new Button("Next");
                ButtonType exitType = new ButtonType("Exit", ButtonBar.ButtonData.CANCEL_CLOSE);
                dialog.getDialogPane().getButtonTypes().add(exitType);
                HBox buttons = new HBox(10, back, next);
                VBox content = new VBox(15, ticketInfo, buttons);
                dialog.getDialogPane().setContent(content);
                back.setDisable(true);
                next.setDisable(num == 1);
                ticketInfo.setText(getStringTicketInfo(tickets[countUrgent]));
                next.setOnAction(e -> {
                    if (countUrgent < num - 1) {
                        countUrgent++;
                    }
                    back.setDisable(countUrgent == 0);
                    next.setDisable(countUrgent == num - 1);

                    ticketInfo.setText(getStringTicketInfo(tickets[countUrgent]));
                });
                back.setOnAction(e -> {
                    if (countUrgent > 0) {
                        countUrgent--;
                    }
                    back.setDisable(countUrgent == 0);
                    next.setDisable(countUrgent == num - 1);
                    ticketInfo.setText(getStringTicketInfo(tickets[countUrgent]));
                });
                dialog.getDialogPane().setPrefSize(420, 330);
                content.setPadding(new Insets(20));
                dialog.showAndWait();
            });
            task.setOnFailed((ev)->{
                Throwable e = task.getException();
                errAlert("Incorrect argument", null, e.getMessage()).showAndWait();
            });
            thread.setDaemon(true);
            thread.start();

        } catch (TicketServiceException | IllegalArgumentException e) {
            errAlert(e.getClass().toString(), null, e.getMessage()).showAndWait();
        }
    }

    private void handleMerge(Button merge,Button load, Button add, Button editable, Button delete, Button nextTicket, Button changeP, Button cancel, TableView<Ticket> table, Stage stage, ProgressBar progressBar, Label percentProgress, ObservableList<Ticket> array, HeapVisualizer canvas) {
        if (heap == null) {
            Alert alert = errAlert("Merge error", null, "Main queue is not created");
            alert.showAndWait();
            return;
        }
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Choose File");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Files", "*.json", "*.bin"));
        File file = fileChooser.showOpenDialog(stage);
        try {
            if (file == null) {
                return;
            }
            Path path = file.toPath();
            String filename = String.valueOf(path.getFileName()).toLowerCase();
            int index = filename.lastIndexOf(".");

            if (index > 0) {
                String extension = filename.substring(index + 1);
                Serializer serializer = switch (extension) {
                    case "json" -> new JsonSerializer();
                    case "bin" -> new BinSerializable();
                    default -> throw new IllegalArgumentException("File extension is incorrect: " + filename);
                };
                setMergeControls(true, load, merge, add, editable, delete, nextTicket, changeP, cancel, table);
                Task<BinHeap<Ticket>> loader = new Task<>() {
                    @Override
                    protected BinHeap<Ticket> call() throws Exception {
                        return serializer.load(file.toPath(), comparator);
                    }
                };
                progressBar.setProgress(ProgressIndicator.INDETERMINATE_PROGRESS);
                percentProgress.setText("In processing..");
                Thread thread = new Thread(loader);
                loader.setOnSucceeded(e -> {
                    int sourceVersion = serializer.getLoadVersion();
                    if (sourceVersion < SchemaVersions.CURRENT_VERSION) {
                        if (!confirmMigration("Migration confirmation", "This file uses version " + sourceVersion + ". Migrate to version " + SchemaVersions.CURRENT_VERSION + "?\n\n" + "Missing fields will be filled with default values. " + "The original file will not be changed.")) {
                            progressBar.setProgress(0);
                            setMergeControls(false, load, merge, add, editable, delete, nextTicket, changeP, cancel, table);
                            return;
                        }
                    }
                    progressBar.setProgress(1);
                    percentProgress.setText("100%");
                    int version = sourceVersion;
                    Runnable unlockControls = () -> setMergeControls(false,load, merge, add, editable, delete, nextTicket, changeP, cancel, table);
                    if (version < SchemaVersions.CURRENT_VERSION) {
                            boolean accepted = confirmMigration("Migration confirmation", "File version: " + version + ". Migrate to version " + SchemaVersions.CURRENT_VERSION + "?");
                            if (!accepted) {unlockControls.run();unBind(progressBar, percentProgress, "Canceled", 0);return;}
                        }
                    try {
                        startMergeTask(loader.get(), progressBar, percentProgress, array, canvas, cancel, unlockControls);
                    } catch (InterruptedException | ExecutionException ex) {
                        errAlert(ex.getClass().toString(),null,ex.getMessage());
                    }
                });
                loader.setOnCancelled((e) -> {
                    progressBar.setProgress(0);
                    percentProgress.setText("Canceled");
                    Alert alert = new Alert(Alert.AlertType.WARNING);
                    alert.setTitle("Canceled");
                    alert.setHeaderText("Load tickets");
                    alert.setContentText("Loading Canceled");
                    setMergeControls(false, load, merge, add, editable, delete, nextTicket, changeP, cancel, table);
                    alert.show();
                });
                loader.setOnFailed(e -> {
                    progressBar.setProgress(0);
                    percentProgress.setText("Failed");
                    Throwable ex = loader.getException();
                    Alert alert;
                    if (ex instanceof SerialException exception) {
                        alert = errAlert("Loading error", exception.getCode().toString(), exception.getShortMessage());
                    } else {
                        alert = errAlert("Loading error", null, ex.getMessage());
                    }
                    setMergeControls(false, load, merge, add, editable, delete, nextTicket, changeP, cancel, table);
                    alert.showAndWait();
                });
                cancel.setOnAction((event) -> {
                    loader.cancel();
                });
                thread.setDaemon(true);
                thread.start();

            } else {
                throw new IllegalArgumentException("File extension is incorrect: " + filename);
            }
        } catch (IllegalArgumentException e) {
            Alert alert = errAlert(e.getClass().toString(), null, e.getMessage());
            alert.showAndWait();
        }

    }
    private void startMergeTask(BinHeap<Ticket> other, ProgressBar progressBar, Label percentProgress, ObservableList<Ticket> array, HeapVisualizer canvas, Button cancel, Runnable unlockControls) {
        unBind(progressBar, percentProgress, "Merging...", -1);
        cancel.setDisable(true);
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                try {
                    client.merge(other);
                }catch (InterruptedException | IOException e){
                    throw new TicketServiceException(e.getMessage(),TicketServiceException.ServiceCode.INVALID_ARGUMENT);
                }
                return null;
            }
        };
        task.setOnSucceeded(event -> {
            try {
                refreshView(array, canvas);
                unBind(progressBar, percentProgress, "100%", 1);
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Merge");
                alert.setHeaderText("Queues merged successfully");
                alert.setContentText(null);
                alert.show();
            } finally {
                unlockControls.run();
            }
        });
        task.setOnFailed(event -> {
            try {
                unBind(progressBar, percentProgress, "Failed", 0);
                errAlert("Merge Exception", null, task.getException().getMessage()).showAndWait();
            } finally {
                unlockControls.run();
            }
        });
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
    }
    private void handleEdit(TableView<Ticket> table, ObservableList<Ticket> array, HeapVisualizer canvas) {
        Ticket selected = table.getSelectionModel().getSelectedItem();
        try {
            if (selected == null) {
                throw new IllegalArgumentException("Field is null");
            }
            TicketForm form = editdialog("edit Field",true);
            form.comboType.setDisable(true);
            form.cardNum.setText(String.valueOf(selected.getCardNumber()));
            form.name.setText(selected.getName());
            form.office.setText(String.valueOf(selected.getOffice()));
            form.priority.getSelectionModel().select(selected.getPriority());
            form.time.setText(String.valueOf(selected.getTime()));
            form.confirmed.getSelectionModel().select(selected.isConfirmed());
            form.comment.setText(selected.getComment());
            if (selected instanceof HomeTicket home) {
                form.comboType.getSelectionModel().select(TicketType.HOME);
                form.address.setText(home.getAdres());
                form.address.setDisable(false);
            } else {
                form.comboType.getSelectionModel().select(TicketType.REGULAR);
            }
            Optional<ButtonType> showres = form.dialog.showAndWait();
            if (showres.isPresent() && showres.get() == ButtonType.OK) {
                Ticket ticket = applyTicketForm(form,true,selected.getCardNumber());
                if (getStringTicketInfo(selected).equals(getStringTicketInfo(ticket))) {
                    return;
                }
                Task<Void> task = new Task<>() {
                    @Override
                    protected Void call() throws Exception {
                        client.update(ticket);
                        return null;
                    }
                };
                Thread thread = new Thread(task);
                task.setOnSucceeded(ev -> {
                    refreshView(array, canvas);
                });
                task.setOnFailed((ev)->{
                    Throwable e = task.getException();
                    errAlert("Incorrect argument", null, e.getMessage()).showAndWait();
                });
                thread.setDaemon(true);
                thread.start();
            }
        } catch (TicketServiceException | IllegalArgumentException | DateTimeParseException | NoSuchElementException e) {
            Alert alert = errAlert("Incorrect argument", null, e.getMessage());
            alert.showAndWait();
        }
    }

    private void loadSerialize(String extension,File file,ObservableList<Ticket> array, HeapVisualizer canvas, ProgressBar progressBar, Label percentProgress, Button cancel, Button loadCsv, Button merge, Button add, Button editable, Button delete, Button nextTicket, Button changeP, TableView<Ticket> table){
        try {
            Serializer serializer = switch (extension) {
                case "json" -> new JsonSerializer();
                case "bin" -> new BinSerializable();
                default -> throw new IllegalArgumentException("File extension is incorrect");
            };
            setMergeControls(true,loadCsv, merge, add, editable, delete, nextTicket, changeP, cancel, table);
            Task<Void> load = new Task<>() {
                @Override
                protected Void call() throws Exception {
                    client.imp(file.toPath(),extension);
                    return null;
                }
            };
            progressBar.setProgress(ProgressIndicator.INDETERMINATE_PROGRESS);
            percentProgress.setText("In processing..");
            Thread thread = new Thread(load);
            load.setOnSucceeded(e -> {
                progressBar.setProgress(1);
                percentProgress.setText("100%");
                refreshView(array,canvas);
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Load information");
                alert.setHeaderText("Table is successful loaded");
                setMergeControls(false, loadCsv,merge, add, editable, delete, nextTicket, changeP, cancel, table);
                alert.show();
            });
            load.setOnCancelled((e) -> {
                progressBar.setProgress(0);
                percentProgress.setText("Canceled");
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Canceled");
                alert.setHeaderText("Load tickets");
                alert.setContentText("Loading Canceled");
                setMergeControls(false,loadCsv, merge, add, editable, delete, nextTicket, changeP, cancel, table);
                alert.show();
            });
            load.setOnFailed(e -> {
                progressBar.setProgress(0);
                percentProgress.setText("Failed");
                Throwable ex = load.getException();
                Alert alert;
                if(ex instanceof SerialException exception){
                     alert = errAlert("Loading error", exception.getCode().toString(), exception.getShortMessage());
                }else {
                    alert = errAlert("Loading error",null,ex.getMessage());
                }
                setMergeControls(false,loadCsv, merge, add, editable, delete, nextTicket, changeP, cancel, table);
                alert.showAndWait();
            });
            cancel.setOnAction((event) -> {
                load.cancel();
            });
            thread.setDaemon(true);
            thread.start();

        }catch (IllegalArgumentException e){
            Alert alert = errAlert(e.getClass().toString(),null,e.getMessage());
            alert.showAndWait();
        }

    }
    private void handleLoad(Stage stage,ObservableList<Ticket> array, HeapVisualizer canvas, ProgressBar progressBar, Label percentProgress, Button cancel, Button loadCsv, Button merge, Button add, Button editable, Button delete, Button nextTicket, Button changeP, TableView<Ticket> table) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Choose file");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Files", "*.csv","*.json","*.bin"));
        File file = fileChooser.showOpenDialog(stage);
        try {
            if(file == null){
                return;
            }
            Path path = file.toPath();
            String filename= String.valueOf(path.getFileName()).toLowerCase();
            int index = filename.lastIndexOf(".");

            if (index > 0) {
                String extension = filename.substring(index + 1);
                switch (extension){
                    case "json","bin"->loadSerialize(extension,file,array,canvas,progressBar,percentProgress,cancel,loadCsv,merge,add,editable,delete,nextTicket,changeP,table);
                    default -> throw new IllegalArgumentException("File extension is incorrect: " + filename);
                }
            } else {
                throw new IllegalArgumentException("File extension is incorrect: "+filename);
            }
        } catch (IllegalArgumentException e){
            Alert alert = errAlert(e.getClass().toString(),null,e.getMessage());
            alert.showAndWait();
        }
    }

    private Path getErrorLogPath(Path csvPath) {
        String fileName = csvPath.getFileName().toString();
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex > 0) {
            fileName = fileName.substring(0, dotIndex);
        }
        return csvPath.resolveSibling(fileName + "_errors.txt");
    }
    private void handleSave(Stage stage, Button edit, Button changeP, TableView<Ticket> table){
        if (activeSaves > 0) {
            return;
        }
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Save format");
        dialog.setHeaderText("Choose format");
        ComboBox<String> comboBox = new ComboBox<>();
        comboBox.getItems().addAll("JSON","BIN");
        comboBox.getSelectionModel().selectFirst();
        Button buttonSave = new Button("Save");
        TextField versionStr = new TextField();
        versionStr.setPromptText("input format version");
        VBox vBox = new VBox(20);
        HBox hBox = new HBox(20);
        hBox.getChildren().add(comboBox);
        hBox.getChildren().add(buttonSave);
        vBox.getChildren().add(hBox);
        vBox.getChildren().add(versionStr);
        dialog.getDialogPane().setContent(vBox);
        ButtonType exitType = new ButtonType("Exit", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(exitType);
        buttonSave.setOnAction((event)->{
            try {
                String version = versionStr.getText();
                int schema_version = Integer.parseInt(version);
                if(schema_version>CURRENT_VERSION||schema_version<MIN_SUPPORTED_VERSION){
                    throw new NumberFormatException();
                }
                if (schema_version < SchemaVersions.CURRENT_VERSION) {
                    if (!confirmMigration("Downgrade confirmation", "Save this file as version " + schema_version + "?\n\n" + "Some new fields will be lost in the saved file. " + "Your current data will not be changed.")) {
                        return;
                    }
                }
                String format = comboBox.getValue().toLowerCase();
                handleSaver(format,stage,edit,changeP,table,dialog,buttonSave,schema_version);
            } catch (NumberFormatException e) {
                Alert alert = errAlert("Incorrect version",null,"UNSUPPORTED VERSION");
                alert.showAndWait();


            }
        });
        dialog.show();
    }

    private void handleSaver(String format,Stage stage, Button edit, Button changeP, TableView<Ticket> table,Dialog<Void> dialog,Button saveButton,int version) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save "+format);
        fileChooser.setInitialFileName("tickets."+format);
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(format.toUpperCase()+" files", "*."+format));
        File file = fileChooser.showSaveDialog(stage);
        if (file != null) {
            if (!file.getName().toLowerCase().endsWith("."+format)) {
                file = new File(file.getAbsolutePath() + "."+format);
            }
            Path path =file.toPath();
            activeSaves++;
            edit.setDisable(true);
            changeP.setDisable(true);
            saveButton.setDisable(true);
            Task<Void> save = new Task<>() {
                @Override
                protected Void call() throws Exception {
                    byte[] arr = client.export(version,format);
                    if(arr!=null){
                        try {
                            Files.write(path,arr);
                        } catch (IOException ex) {
                            throw new IOException(ex.getMessage());
                        }
                    }
                    return null;
                }
            };
            save.setOnSucceeded((e) -> {
                dialog.close();
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Save successfully");
                alert.setHeaderText(null);
                alert.setContentText("File save successfully");
                alert.show();
                activeSaves--;
                saveButton.setDisable(false);
                restoreEditButtons(table, edit, changeP);
            });
            save.setOnFailed((ev) -> {
                dialog.close();
                Throwable e = save.getException();
                Alert al;
                if(e instanceof SerialException ex){
                    al = errAlert(ex.getCode().toString(),null,ex.getShortMessage());
                }else {
                   al= errAlert(e.getClass().toString(), null, e.getMessage());
                }
                al.showAndWait();
                activeSaves--;
                saveButton.setDisable(false);
                restoreEditButtons(table, edit, changeP);
            });
            save.setOnCancelled(e -> {
                dialog.close();
                activeSaves--;
                saveButton.setDisable(false);
                restoreEditButtons(table, edit, changeP);
            });
            Thread thread = new Thread(save);
            thread.setDaemon(true);
            thread.start();
        }
    }

    private void restoreEditButtons(TableView<Ticket> table, Button edit, Button changeP) {
        Ticket selectedTicket = table.getSelectionModel().getSelectedItem();

        if (selectedTicket instanceof Editable && !heapWriteLocked && activeSaves == 0) {
            edit.setDisable(false);
            changeP.setDisable(false);
        } else {
            edit.setDisable(true);
            changeP.setDisable(true);
        }
    }

    private void unBind(ProgressBar progressBar, Label percentProgress, String text, double progress) {
        progressBar.progressProperty().unbind();
        progressBar.setProgress(progress);
        percentProgress.textProperty().unbind();
        percentProgress.setText(text);
    }

    private void refreshView(ObservableList<Ticket> array, HeapVisualizer canvas) {
        Task<List<Ticket>> task = new Task<>() {
            @Override
            protected List<Ticket> call() throws Exception {
                return client.findAll();
            }
        };
        Thread thread = new Thread(task);
        task.setOnSucceeded(ev -> {
            List<Ticket> list = task.getValue();
            BinHeap<Ticket> tickets = new BinHeap<>(comparator);
            for(Ticket ticket: list) {
                tickets.add(ticket);
            }
            heap=tickets;
            refreshTable(array,tickets);
            canvas.redraw(tickets);
        });
        task.setOnFailed((ev)->{
            Throwable e = task.getException();
            errAlert(e.getClass().toString(), null, e.getMessage()).showAndWait();
        });
        thread.setDaemon(true);
        thread.start();
    }

    private void listenerTableProperty(TableView<Ticket> table, Button delete, Button editable, Button changeP) {
        table.getSelectionModel().selectedItemProperty().addListener((observable, oldTicket, newTicket) -> {
            if (heapWriteLocked) {
                delete.setDisable(true);
                editable.setDisable(true);
                changeP.setDisable(true);
                return;
            }
            if (newTicket != null) {
                delete.setDisable(false);
            } else {
                delete.setDisable(true);
            }
            restoreEditButtons(table, editable, changeP);
        });
    }

    private Alert errAlert(String title, String header, String context) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(context);
        return alert;
    }

    private Alert infoAlertTicket(String title, String header, Ticket ticket, String context) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(header);
        alert.setContentText(context + getStringTicketInfo(ticket));
        return alert;
    }

    private void refreshTable(ObservableList<Ticket> array,BinHeap<Ticket> heap) {
        array.clear();
        int size = Math.min(heap.getSize(), MAX_TABLE_ITEMS);
        for (int i = 0; i < size; i++) {
            array.add(heap.get(i));
        }
    }

    private void setMergeControls(boolean running,Button load, Button merge, Button add, Button editable, Button delete, Button nextTicket, Button changeP, Button cancel, TableView<Ticket> table) {
        heapWriteLocked = running;
        if (running) {
            load.setDisable(true);
            merge.setDisable(true);
            add.setDisable(true);
            editable.setDisable(true);
            delete.setDisable(true);
            nextTicket.setDisable(true);
            changeP.setDisable(true);
            cancel.setDisable(false);
        } else {
            load.setDisable(false);
            merge.setDisable(false);
            add.setDisable(false);
            cancel.setDisable(true);
            nextTicket.setDisable(false);
            Ticket selected = table.getSelectionModel().getSelectedItem();
            delete.setDisable(selected == null);
            restoreEditButtons(table, editable, changeP);
        }
    }

    private String getStringTicketInfo(Ticket ticket) {
        String info = "\nType: " + ticket.getClass().getSimpleName() + "\nCard Number: " + ticket.getCardNumber() + "\nName: " + ticket.getName() + "\nOffice: " + ticket.getOffice() + "\nPriority: " + ticket.getPriority() + "\nTime: " + ticket.getTime().toString()+"\nComment: "+ticket.getComment()+"\nConfirmed: "+ticket.isConfirmed();
        if (ticket instanceof HomeTicket homeTicket) {
            info += "\nAddress: " + homeTicket.getAdres();
        }
        return info;
    }
    private TicketForm editdialog(String title,boolean edit) {
        TicketForm form = new TicketForm();
        GridPane grid = new GridPane();
        form.dialog.setTitle(title);
        form.dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        grid.setHgap(15);
        grid.setVgap(20);
        form.comboType.getItems().addAll(TicketType.REGULAR, TicketType.HOME);
        form.confirmed.getItems().addAll(false,true);
        form.comboType.getSelectionModel().selectFirst();
        form.priority.getItems().addAll(0, 1, 2, 3);
        form.priority.getSelectionModel().selectFirst();
        form.confirmed.getSelectionModel().selectFirst();
        grid.add(form.comboType, 1, 0);
        grid.add(new Label("Type: "), 0, 0);
        grid.add(form.cardNum, 1, 1);
        grid.add(new Label("Card Number: "), 0, 1);
        grid.add(form.name, 1, 2);
        grid.add(new Label("Name: "), 0, 2);
        grid.add(form.office, 1, 3);
        grid.add(new Label("Office: "), 0, 3);
        grid.add(form.priority, 1, 4);
        grid.add(new Label("Priority: "), 0, 4);
        grid.add(new Label("Time: "), 0, 5);
        grid.add(form.time, 1, 5);
        grid.add(form.address, 1, 8);
        grid.add(new Label("Comment:"),0,6);
        grid.add(form.comment,1,6);
        grid.add(new Label("Confirmed:"),0,7);
        grid.add(form.confirmed,1,7);
        grid.add(new Label("Address: "), 0, 8);
        form.dialog.getDialogPane().setContent(grid);
        form.dialog.setWidth(800);
        form.dialog.setHeight(600);
        form.address.setDisable(true);
        form.cardNum.setDisable(edit);
        form.comboType.setOnAction(event2 -> {
            TicketType typed = form.comboType.getValue();
            form.address.setDisable(typed == TicketType.REGULAR);
        });
        return form;
    }

    private Ticket applyTicketForm(TicketForm form,boolean edit,int oldCard) {
        TicketType typed = form.comboType.getValue();
        int cardNumber;
        if(!edit) {
            cardNumber = Integer.parseInt(form.cardNum.getText());
        }else {
            cardNumber=oldCard;
        }
        String addname = form.name.getText();
        int off = Integer.parseInt(form.office.getText());
        int priOrity = form.priority.getValue();
        LocalTime tme = LocalTime.parse(form.time.getText());
        String comment = form.comment.getText();
        boolean confirmed = form.confirmed.getValue();
        if (comment.contains(";") || comment.contains("\n") || comment.contains("\r")) {
            throw new IllegalArgumentException("Comment cannot contain semicolons or line breaks");
        }
        if (addname.isBlank() || addname.contains(";")) {
            throw new IllegalArgumentException("Incorrect field name");
        }
        if( !edit &&(cardNumber<=0||off<0)){
            throw new IllegalArgumentException("Incorrect field value");
        }
        if (typed == TicketType.REGULAR) {
            return new RegularTicket(cardNumber, off, addname, priOrity, tme,comment,confirmed);
        } else {
            String adress = form.address.getText();
            if (adress.isBlank() || adress.contains(";")) {
                throw new IllegalArgumentException("Incorrect field address");
            }
            return new HomeTicket(cardNumber, off, addname, priOrity, tme, adress,comment,confirmed);
        }
    }
    private boolean confirmMigration(String title, String contentText) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(contentText);
        ButtonType confirm = new ButtonType("Confirm", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        alert.getButtonTypes().setAll(confirm, cancel);
        return alert.showAndWait().orElse(cancel) == confirm;
    }
}